// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.IOException;
import java.net.URL;
import java.util.Arrays;
import java.util.Random;

public final class PrivateFileTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        for (String input : new String[] {"file:///sdcard/a","intent://other","content://contacts/1",
                "javascript:alert(1)","http://example.org","https://alice@example.org",
                "https://site.invalid\\@evil.invalid","data:text/html,a","https://example.org:65536",
                "about:blank","//site.invalid","private@example.org"}) {
            check(PrivateFile.web(input) == null);
            check(PrivateFile.address(input) == null);
        }
        check("https://example.org/path".equals(PrivateFile.address("example.org/path")));
        check("https://duckduckgo.com/?q=two+words".equals(PrivateFile.address("two words")));
        URL url = PrivateFile.download("https://example.org/files/a.png");
        check(PrivateFile.sameOrigin("https://example.org:443/",url));
        check(!PrivateFile.sameOrigin(null,url));
        check(!PrivateFile.sameOrigin("https://example.org:8443/",url));
        check(!PrivateFile.sameOrigin("https://example.org.evil.invalid/",url));
        PrivateFile file = new PrivateFile("sample","Audio/Wav; charset=utf-8");
        check(file.type.equals("audio/wav"));
        byte[] src = new byte[200003];
        new Random(47).nextBytes(src);
        file.write(src,0,52000);
        file.write(src,52000,src.length-52000);
        byte[] result = new byte[90000];
        check(file.readAt(65531,result,0,result.length) == result.length);
        check(Arrays.equals(result,Arrays.copyOfRange(src,65531,65531+result.length)));
        check(file.readAt(src.length-2, result, 7, 8) == 2);
        check(file.readAt(src.length,result,0,2) == -1);
        java.io.InputStream stream = file.stream();
        check(stream.read() == (src[0] & 255));
        check(stream.read(result) == result.length);
        check(Arrays.equals(result,Arrays.copyOfRange(src,1,1 + result.length)));
        while (file.size() < PrivateFile.LIMIT)
            file.write(src,0,Math.min(src.length,PrivateFile.LIMIT-file.size()));
        try { file.write(1); throw new AssertionError(); } catch (IOException ok) { }
        file.erase();
        check(stream.read() == -1);
        check(file.size() == 0 && file.readAt(0,result,0,1) == -1);
        try { file.write(1); throw new AssertionError(); } catch (IOException ok) { }
        System.out.println("Private address, cookie scope, memory limit, seek and discard checks passed");
    }
}
