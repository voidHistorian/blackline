// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.net.URI;
import java.io.IOException;

public final class UpdateReleaseTest {
    private static int count;
    static void expect(boolean ok) {
        if (!ok) throw new AssertionError("Release check "+(count+1));
        count++;
    }
    public static void main(String[] args) throws Exception {
        String tag="v1.8.0";
        String prefix="https://github.com/voidHistorian/blackline/releases/download/"+tag+"/";
        String name="Blackline-1.8.0.apk", preview="Blackline-Preview-1.8.0.apk";
        String digest="sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
        UpdateRelease release=UpdateRelease.asset(false,tag,name,prefix+name,3,digest);
        String legacy="av-xperia-1.2.0.apk";
        expect(UpdateRelease.asset(false,"v1.2.0",legacy,
                "https://github.com/voidHistorian/blackline/releases/download/v1.2.0/"+legacy,3,digest)!=null);
        expect(release.verified(new byte[]{97,98,99}));
        expect(!release.verified(new byte[]{97,98,98}));
        expect(!release.verified(new byte[]{97,98}));
        expect(UpdateRelease.asset(false,"v1.8.0-preview",name,prefix+name,3,digest)==null);
        expect(UpdateRelease.asset(false,tag,preview,prefix+preview,3,digest)==null);
        expect(UpdateRelease.asset(true,tag,name,prefix+name,3,digest)==null);
        expect(UpdateRelease.asset(false,"v1.8.0","other.apk",prefix+"other.apk",3,digest)==null);
        expect(UpdateRelease.newer("1.10.0","1.8.1-preview"));
        expect(!UpdateRelease.newer("1.7.1","1.7.1-dev"));
        expect(!UpdateRelease.newer("1.2.0","1.7.1-dev"));
        expect(!UpdateRelease.newer("1.8.x","1.7.1-dev"));
        expect(UpdateRelease.trustedRedirect(URI.create("https://release-assets.githubusercontent.com/file")));
        for (String url:new String[]{"http://objects.githubusercontent.com/a","https://release-assets.githubusercontent.com.invalid/a",
                "https://example.org/a","https://user@objects.githubusercontent.com/a"}) {
            expect(!UpdateRelease.trustedRedirect(URI.create(url)));
        }
        for (String url:new String[]{"https://example.org/"+name,prefix+name+"?x=1"}) {
            try { UpdateRelease.asset(false,tag,name,url,3,digest);throw new AssertionError(); }
            catch (IOException ignored) { count++; }
        }
        Object[] signer={"expected"};
        expect(release.compatible("pkg","pkg","1.7.1-dev","1.8.0",14,15,signer,signer));
        expect(!release.compatible("pkg","else","1.7.1-dev","1.8.0",14,15,signer,signer));
        expect(!release.compatible("pkg","pkg","1.7.1-dev","1.8.0",14,14,signer,signer));
        expect(!release.compatible("pkg","pkg","1.7.1-dev","1.8.0-preview",14,15,signer,signer));
        expect(!release.compatible("pkg","pkg","1.7.1-dev","1.8.0",14,15,signer,new Object[]{"other"}));
        System.out.println(count+" release checks passed");
    }
}
