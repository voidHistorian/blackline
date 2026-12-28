// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.IOException;
import java.net.URI;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** Public release metadata is untrusted. Android verifies the APK again at installation. */
final class UpdateRelease {
    static final String REPO="voidHistorian/blackline";
    static final int LIMIT=64*1024*1024;
    final String version, url, digest;
    final int size;

    private UpdateRelease(String version, String url, String digest, int size) {
        this.version=version;
        this.url=url;
        this.digest=digest;
        this.size=size;
    }

    static String base(String version) {
        return version.replaceFirst("-(dev|preview)$","");
    }

    private static boolean valid(String version) {
        return version.matches("(0|[1-9][0-9]{0,5})(\\.(0|[1-9][0-9]{0,5})){2}");
    }

    static boolean newer(String next,String current) {
        if (!valid(next) || !valid(base(current))) return false;
        String[] a=next.split("\\."), b=base(current).split("\\.");
        for (int i=0;i<3;i++) {
            int delta=Integer.parseInt(a[i])-Integer.parseInt(b[i]);
            if (delta!=0) return delta>0;
        }
        return false;
    }

    static UpdateRelease asset(boolean prerelease,String tag,String name,
                               String url,long size,String digest) throws IOException {
        if (prerelease) return null;
        String v=tag.replaceFirst("^v","");
        if (!valid(v)) return null;
        String expected="Blackline-"+v+".apk";
        if (!expected.equals(name) && !("av-xperia-"+v+".apk").equals(name)) return null;
        String link="https://github.com/"+REPO+"/releases/download/"+tag+"/"+name;
        if (!link.equals(url) || size<1 || size>LIMIT || !digest.matches("sha256:[a-f0-9]{64}"))
            throw new IOException("Unverified release");
        return new UpdateRelease(v,link,digest.substring(7),(int)size);
    }

    static boolean trustedRedirect(URI uri) {
        return "https".equals(uri.getScheme()) && uri.getRawUserInfo()==null
            && (uri.getPort()==-1 || uri.getPort()==443) && uri.getFragment()==null
            && ("release-assets.githubusercontent.com".equals(uri.getHost())
                || "objects.githubusercontent.com".equals(uri.getHost()));
    }

    boolean compatible(String installed,String target,String current,String next,
                       long currentCode,long nextCode,Object[] signer,Object[] candidate) {
        return installed.equals(target) && currentCode<nextCode && newer(version,current)
            && (version.equals(next) || (version+"-dev").equals(next))
            && signer!=null && candidate!=null && signer.length==1 && candidate.length==1
            && signer[0]!=null && signer[0].equals(candidate[0]);
    }

    boolean verified(byte[] data) {
        if (data.length!=size) return false;
        try {
            StringBuilder hex=new StringBuilder();
            for (byte b:MessageDigest.getInstance("SHA-256").digest(data))
                hex.append(String.format(Locale.ROOT,"%02x",b&255));
            return digest.contentEquals(hex);
        } catch (NoSuchAlgorithmException unavailable) { return false; }
    }
}
