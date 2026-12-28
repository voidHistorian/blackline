// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** No use of the browser process, credentials, analytics or device identifiers. */
final class UpdateClient {
    private static final String FEED="https://api.github.com/repos/"+UpdateRelease.REPO+"/releases?per_page=30";
    private volatile HttpsURLConnection active;
    private volatile boolean cancelled;

    void cancel() {
        cancelled=true;
        HttpsURLConnection connection=active;
        if (connection!=null) connection.disconnect();
    }

    private void check() throws InterruptedIOException {
        if (cancelled || Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
    }

    private byte[] read(URI uri,int expected,int redirects) throws IOException {
        check();
        HttpsURLConnection c=(HttpsURLConnection)uri.toURL().openConnection();
        active=c;
        try {
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(10000);
            c.setReadTimeout(15000);
            c.setUseCaches(false);
            c.setRequestProperty("Accept-Encoding","identity");
            c.setRequestProperty("User-Agent","Blackline-Updates");
            int status=c.getResponseCode();
            if (redirects>0 && (status==301 || status==302 || status==303 || status==307 || status==308)) {
                String to=c.getHeaderField("Location");
                if (to==null || !UpdateRelease.trustedRedirect(URI.create(to))) throw new IOException();
                return read(URI.create(to),expected,redirects-1);
            }
            if (status!=200) throw new IOException();
            int limit=expected==0 ? 1024*1024 : expected;
            if (c.getContentLengthLong()>limit) throw new IOException();
            try (InputStream in=c.getInputStream()) {
                if (expected!=0) {
                    byte[] bytes=new byte[expected];
                    for (int pos=0;pos<expected;) {
                        check();
                        int n=in.read(bytes,pos,Math.min(expected-pos,65536));
                        if (n<0) throw new EOFException();
                        pos+=n;
                    }
                    if (in.read()!=-1) throw new IOException();
                    return bytes;
                }
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                byte[] buffer=new byte[8192];
                for (int n;(n=in.read(buffer))!=-1;) {
                    check();
                    if (out.size()+n>limit) throw new IOException();
                    out.write(buffer,0,n);
                }
                return out.toByteArray();
            }
        } finally { c.disconnect(); active=null; }
    }

    UpdateRelease latest() throws IOException,JSONException {
        JSONArray releases=new JSONArray(new String(read(URI.create(FEED),0,0),StandardCharsets.UTF_8));
        UpdateRelease best=null;
        for (int i=0;i<releases.length();i++) {
            JSONObject release=releases.getJSONObject(i);
            if (release.getBoolean("draft")) continue;
            JSONArray assets=release.getJSONArray("assets");
            for (int j=0;j<assets.length();j++) {
                JSONObject a=assets.getJSONObject(j);
                if (!"uploaded".equals(a.optString("state"))) continue;
                UpdateRelease item=UpdateRelease.asset(release.getBoolean("prerelease"),
                        release.getString("tag_name"),a.getString("name"),a.getString("browser_download_url"),
                        a.getLong("size"),a.optString("digest",""));
                if (item!=null && (best==null || UpdateRelease.newer(item.version,best.version))) best=item;
            }
        }
        return best;
    }

    byte[] fetch(Context context,UpdateRelease release) throws Exception {
        byte[] data=read(URI.create(release.url),release.size,3);
        if (!release.verified(data)) throw new IOException();
        check();
        File path=File.createTempFile("release-", ".apk", context.getCacheDir());
        try {
            try (OutputStream out=new FileOutputStream(path)) { out.write(data); }
            PackageManager pm=context.getPackageManager();
            PackageInfo old=pm.getPackageInfo(context.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
            PackageInfo next=pm.getPackageArchiveInfo(path.getPath(),PackageManager.GET_SIGNING_CERTIFICATES);
            if (next==null || next.signingInfo==null || old.signingInfo==null
                    || !release.compatible(old.packageName,next.packageName,old.versionName,next.versionName,
                        old.getLongVersionCode(),next.getLongVersionCode(),
                        old.signingInfo.getApkContentsSigners(),next.signingInfo.getApkContentsSigners()))
                throw new IOException();
            return data;
        } finally { path.delete(); }
    }
}
