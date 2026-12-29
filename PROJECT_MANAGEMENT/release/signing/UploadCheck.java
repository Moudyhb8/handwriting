// Read-only gate. No keystore access, signing, upload or account management.
// Java 17+ source-file mode. Run "java UploadCheck.java self-test" for offline fixtures.
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.jar.*;
import java.util.concurrent.TimeUnit;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;

class UploadCheck {
    static final String APP = "com.handscript.app";
    static final String NS = "http://schemas.android.com/apk/res/android";
    static final long ARCHIVE_MAX = 512L << 20;
    static final long CONTENT_MAX = 1024L << 20;

    static class Block extends RuntimeException {
        Block(String code) { super(code); }
    }

    static void require(boolean ok, String code) {
        if (!ok) throw new Block(code);
    }

    static String hex(String value) {
        require(value.matches("(?i)[a-f0-9]{64}|(?:[a-f0-9]{2}:){31}[a-f0-9]{2}"), "SHA256_FORMAT");
        return value.replace(":", "").toLowerCase(Locale.ROOT);
    }

    record Approval(int highest, int code, String version, String unsignedSha, String certSha, String toolSha) {
        Approval {
            require(highest >= 0 && code > Math.max(6, highest), "VERSION_NOT_ABOVE_ARCHIVE_AND_TRACKS");
            require(version.matches("[0-9]+\\.[0-9]+\\.[0-9]+"), "VERSION_NAME");
            unsignedSha = hex(unsignedSha);
            certSha = hex(certSha);
            toolSha = hex(toolSha);
            require(!unsignedSha.equals(certSha) && !unsignedSha.equals(toolSha) && !certSha.equals(toolSha),
                    "HASH_ROLE");
        }
    }

    static void checkManifest(Approval a, byte[] xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        Element manifest = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml)).getDocumentElement();
        require("manifest".equals(manifest.getTagName()) && APP.equals(manifest.getAttribute("package")), "PACKAGE");
        require(Integer.toString(a.code).equals(manifest.getAttributeNS(NS,"versionCode")), "VERSION_CODE");
        require(a.version.equals(manifest.getAttributeNS(NS,"versionName")), "VERSION_NAME");
        var apps = manifest.getElementsByTagName("application");
        require(apps.getLength()==1, "APPLICATION");
        Element app = (Element) apps.item(0);
        for (String name : List.of("debuggable","testOnly")) {
            require(!app.hasAttributeNS(NS,name) || "false".equals(app.getAttributeNS(NS,name)), "TEST_BUILD");
        }
        for (String name : List.of("allowBackup","usesCleartextTraffic")) {
            require("false".equals(app.getAttributeNS(NS,name)), "RELEASE_FLAGS");
        }
    }

    static String digest(byte[] raw) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw));
    }

    static String digest(InputStream raw, long max) throws Exception {
        try (raw) {
            var h = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            for (int size; (size = raw.read(buf)) >= 0; ) {
                max -= size;
                require(max >= 0, "SIZE_LIMIT");
                h.update(buf,0,size);
            }
            return HexFormat.of().formatHex(h.digest());
        }
    }

    static String fileHash(Path file) throws Exception {
        return digest(Files.newInputStream(file),ARCHIVE_MAX);
    }

    static boolean signatureFile(String name) {
        return name.matches("(?i)META-INF/(?:MANIFEST\\.MF|[A-Z0-9_-]{1,8}\\.(?:SF|RSA|DSA|EC))");
    }

    static void checkSigners(String approved, boolean signed, List<String> signers) {
        if (!signed) require(signers.isEmpty(), "SOURCE_ALREADY_SIGNED");
        else require(signers.size()==1 && approved.equals(signers.get(0)), "SIGNER_OR_COVERAGE");
    }

    static Map<String,String> payload(Path file, boolean signed, String approved) throws Exception {
        var members = new HashMap<String,String>();
        var seen = new HashSet<String>();
        long remaining = CONTENT_MAX;
        try (var jar = new JarFile(file.toFile(),true)) {
            require(jar.size() <= 50000, "ENTRY_LIMIT");
            for (var entry : Collections.list(jar.entries())) {
                String name = entry.getName();
                require(seen.add(name) && !name.startsWith("/") && !name.contains("\\")
                        && !Arrays.asList(name.split("/")).contains(".."), "ARCHIVE_PATH");
                if (entry.isDirectory()) {
                    require(entry.getSize()==0,"NONEMPTY_DIRECTORY");
                    continue;
                }
                require(entry.getSize()>=0 && entry.getSize() <= remaining, "SIZE_LIMIT");
                remaining -= entry.getSize();
                // Reading to EOF is required for the JDK's JAR signature verification.
                String hash = digest(jar.getInputStream(entry),entry.getSize());
                if (signatureFile(name)) {
                    require(signed || name.equalsIgnoreCase("META-INF/MANIFEST.MF"),"SOURCE_ALREADY_SIGNED");
                    continue;
                }
                var fingerprints = new ArrayList<String>();
                CodeSigner[] signers = entry.getCodeSigners();
                if (signers != null) for (var signer : signers) {
                    var leaf = (X509Certificate) signer.getSignerCertPath().getCertificates().get(0);
                    leaf.checkValidity();
                    require(!leaf.getSubjectX500Principal().getName().toLowerCase(Locale.ROOT)
                            .contains("cn=android debug"), "DEBUG_CERTIFICATE");
                    fingerprints.add(digest(leaf.getEncoded()));
                }
                checkSigners(approved,signed,fingerprints);
                members.put(name,hash);
            }
        }
        require(members.keySet().containsAll(Set.of("BundleConfig.pb","base/manifest/AndroidManifest.xml",
                "base/dex/classes.dex")), "BUNDLE_LAYOUT");
        return members;
    }

    static void compare(Map<String,String> source, Map<String,String> signed) {
        require(source.equals(signed), "PAYLOAD_CHANGED");
    }

    static void checkDestination(boolean after, boolean exists) {
        require(after == exists, after ? "SIGNED_COPY_MISSING" : "DESTINATION_EXISTS");
    }

    static void match(String expected, String actual) {
        require(expected.equals(actual), "HASH_MISMATCH");
    }

    // Only the independently pinned local bundletool is launched. Discard its diagnostics.
    static byte[] bundletool(Path tool, String pin, Path bundle, String... command) throws Exception {
        match(pin,fileHash(tool));
        String binary=File.separatorChar=='\\'?"java.exe":"java";
        var args = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"),"bin",binary).toString(),
                "-jar",tool.toString()));
        args.addAll(List.of(command));
        args.add("--bundle="+bundle);
        var pb = new ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.DISCARD);
        for (String key : List.of("JDK_JAVA_OPTIONS","JAVA_TOOL_OPTIONS","_JAVA_OPTIONS")) pb.environment().remove(key);
        Process process = pb.start();
        try {
            process.getOutputStream().close();
            var reader = java.util.concurrent.CompletableFuture.supplyAsync(() -> {
                try { return process.getInputStream().readNBytes(2*1024*1024+1); }
                catch (IOException e) { throw new Block("BUNDLETOOL_OUTPUT"); }
            });
            byte[] output = reader.get(90,TimeUnit.SECONDS);
            require(output.length<=2*1024*1024 && process.waitFor(90,TimeUnit.SECONDS)
                    && process.exitValue()==0, "BUNDLETOOL");
            return output;
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    static Map<String,String> inspect(Approval a, Path tool, Path bundle, boolean signed,
                                      String expectedDigest) throws Exception {
        require(Files.isRegularFile(bundle,LinkOption.NOFOLLOW_LINKS),"INVALID_FILE");
        match(expectedDigest,fileHash(bundle));
        bundletool(tool,a.toolSha,bundle,"validate");
        checkManifest(a,bundletool(tool,a.toolSha,bundle,"dump","manifest","--module=base"));
        var result = payload(bundle,signed,a.certSha);
        match(expectedDigest,fileHash(bundle));
        return result;
    }

    static void verify(String[] args) throws Exception {
        require(args.length==10 && Set.of("before","after").contains(args[0]),"ARGUMENTS");
        boolean after = args[0].equals("after");
        var a = new Approval(Integer.parseInt(args[1]),Integer.parseInt(args[2]),args[3],args[4],args[5],args[6]);
        Path tool = Path.of(args[7]).toAbsolutePath().normalize();
        Path source = Path.of(args[8]).toAbsolutePath().normalize();
        Path candidate = Path.of(args[9]).toAbsolutePath().normalize();
        require(tool.toString().endsWith(".jar") && Files.isRegularFile(tool,LinkOption.NOFOLLOW_LINKS),"BUNDLETOOL");
        require(source.toString().endsWith(".aab") && candidate.toString().endsWith(".aab")
                && !source.equals(candidate) && Files.isDirectory(candidate.getParent()),"ARTIFACT_PATH");
        require(after || Files.notExists(candidate, LinkOption.NOFOLLOW_LINKS), "DESTINATION_EXISTS");
        checkDestination(after,Files.exists(candidate,LinkOption.NOFOLLOW_LINKS));
        var original=inspect(a,tool,source,false,a.unsignedSha);
        if (!after) {
            System.out.println("Source checked. No signature created or certificate checked.");
            return;
        }
        require(Files.isRegularFile(candidate, LinkOption.NOFOLLOW_LINKS)
                && !Files.isSameFile(source,candidate),"SIGNED_COPY_MISSING");
        String signedDigest=fileHash(candidate);
        compare(original,inspect(a,tool,candidate,true,signedDigest));
        match(a.unsignedSha,fileHash(source));
        System.out.println("Local signature, signer, manifest and payload checked. No Play authorisation.");
        System.out.println("AAB SHA-256 "+signedDigest);
    }

    interface TestCase { void run() throws Exception; }
    static int tested;
    static void test(String expected, TestCase run) throws Exception {
        try {
            run.run();
            if (!expected.isEmpty()) throw new AssertionError("Expected "+expected);
        } catch (Block failure) {
            if (!failure.getMessage().equals(expected)) throw new AssertionError(expected);
        }
        tested++;
    }

    static void tests() throws Exception {
        String one="a1".repeat(32), two="b2".repeat(32), three="c3".repeat(32);
        var approval=new Approval(8,9,"1.2.3",one,two,three);
        String xml="<manifest xmlns:android='"+NS+"' package='"+APP+"' android:versionCode='9' "
                +"android:versionName='1.2.3'><application android:allowBackup='false' "
                +"android:usesCleartextTraffic='false'/></manifest>";
        test("",()->checkManifest(approval,xml.getBytes(StandardCharsets.UTF_8)));
        test("VERSION_CODE",()->checkManifest(approval,xml.replace("'9'","'8'").getBytes(StandardCharsets.UTF_8)));
        test("PACKAGE",()->checkManifest(approval,xml.replace(APP,APP+".debug").getBytes(StandardCharsets.UTF_8)));
        test("VERSION_NAME",()->checkManifest(approval,xml.replace("1.2.3","1.2.4").getBytes(StandardCharsets.UTF_8)));
        test("TEST_BUILD",()->checkManifest(approval,xml.replace("<application ","<application android:testOnly='true' ").getBytes(StandardCharsets.UTF_8)));
        test("RELEASE_FLAGS",()->checkManifest(approval,xml.replace("false","true").getBytes(StandardCharsets.UTF_8)));
        test("VERSION_NOT_ABOVE_ARCHIVE_AND_TRACKS",()->new Approval(0,6,"1.0.0",one,two,three));
        test("VERSION_NOT_ABOVE_ARCHIVE_AND_TRACKS",()->new Approval(9,9,"1.0.0",one,two,three));
        test("HASH_ROLE",()->new Approval(8,9,"1.2.3",one,one,three));
        test("HASH_ROLE",()->new Approval(8,9,"1.2.3",one,two,two));
        test("SHA256_FORMAT",()->hex("aabb"));
        test("",()->match(two,hex("B2:".repeat(31)+"B2")));
        test("HASH_MISMATCH",()->match(one,two));
        test("SIGNER_OR_COVERAGE",()->checkSigners(two,true,List.of()));
        test("SIGNER_OR_COVERAGE",()->checkSigners(two,true,List.of(one)));
        test("SIGNER_OR_COVERAGE",()->checkSigners(two,true,List.of(two,three)));
        test("",()->checkSigners(two,true,List.of(two)));
        test("SOURCE_ALREADY_SIGNED",()->checkSigners(two,false,List.of(two)));
        test("",()->checkSigners(two,false,List.of()));
        test("PAYLOAD_CHANGED",()->compare(Map.of("a",one),Map.of("a",two)));
        test("PAYLOAD_CHANGED",()->compare(Map.of("a",one),Map.of("a",one,"b",two)));
        test("PAYLOAD_CHANGED",()->compare(Map.of("a",one,"b",two),Map.of("a",one)));
        test("",()->compare(Map.of("a",one),Map.of("a",one)));
        test("DESTINATION_EXISTS",()->checkDestination(false,true));
        test("SIGNED_COPY_MISSING",()->checkDestination(true,false));
        test("",()->checkDestination(false,false));
        test("",()->require(signatureFile("META-INF/UPLOAD.RSA") && !signatureFile("META-INF/services/example")
                && !signatureFile("assets/UPLOAD.RSA"),"EXCLUSION_SCOPE"));
        System.out.println(tested+" synthetic checks passed. No keys, signing or external services.");
    }

    public static void main(String[] args) {
        try {
            if (args.length==1 && "self-test".equals(args[0])) tests();
            else verify(args);
        } catch (Block e) {
            System.err.println("BLOCKED "+e.getMessage());
            System.exit(2);
        } catch (Exception e) {
            System.err.println("BLOCKED Invalid arguments, input, signature or tool execution.");
            System.exit(3);
        }
    }
}
