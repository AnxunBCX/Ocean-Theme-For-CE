package dev.hmclce.oceantheme;

import org.jackhuang.hmcl.ui.download.VersionsPage;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards Ocean's download integration against the current HMCL CE API. */
final class OceanDownloadApiCompatibilityTest {
    private static final String VERSIONS_SKIN =
            "org.jackhuang.hmcl.ui.download.VersionsPage$VersionsPageSkin";
    private static final String VERSIONS_SKIN_CONSTRUCTOR =
            "<init>(Lorg/jackhuang/hmcl/ui/download/VersionsPage;)V";

    @Test
    void dataPackPageUsesCurrentInstanceAndAddonContracts() throws IOException {
        Path source = Path.of("src", "main", "java", "dev", "hmclce", "oceantheme",
                "OceanDataPackDownloadPage.java");
        String contents = Files.readString(source);

        assertTrue(contents.contains("org.jackhuang.hmcl.ui.instances.DownloadListPage"));
        assertFalse(contents.contains("org.jackhuang.hmcl.ui.versions.DownloadListPage"));
        assertTrue(contents.contains("@Nullable GameInstanceID instanceId"));
        assertTrue(contents.contains("repository.hasInstance(targetInstance)"));
        assertTrue(contents.contains("public RemoteAddon.Type getType()"));
        assertTrue(contents.contains("delegate.getAddonById(downloadProvider, id)"));
        assertTrue(contents.contains("delegate.getAddonFile(projectId, fileId)"));
        assertTrue(contents.contains("delegate.getAddonChangelog(downloadProvider, addonId, versionId)"));
        assertTrue(contents.contains("delegate.getVersionPageUrl(version)"));
    }

    @Test
    void versionsPageSpinnerRedirectPinsTheCurrentConstructor() throws IOException {
        Path source = Path.of("src", "main", "java", "dev", "hmclce", "oceantheme", "mixin",
                "VersionsPageSkinMixin.java");
        String contents = Files.readString(source);
        assertTrue(contents.contains("@Mixin(targets = \"" + VERSIONS_SKIN + "\""));
        assertTrue(contents.contains("method = \"" + VERSIONS_SKIN_CONSTRUCTOR + "\""));
        assertTrue(contents.contains("@At(value = \"NEW\", target = \"com/jfoenix/controls/JFXSpinner\")"));
        assertTrue(targetConstructorCreatesSpinner());
    }

    private static boolean targetConstructorCreatesSpinner() throws IOException {
        String resource = VERSIONS_SKIN.replace('.', '/') + ".class";
        AtomicBoolean createsSpinner = new AtomicBoolean();
        try (InputStream input = VersionsPage.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(input, "Missing HMCL CE target class " + resource);
            new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    if (!"<init>".equals(name)
                            || !"(Lorg/jackhuang/hmcl/ui/download/VersionsPage;)V".equals(descriptor)) {
                        return null;
                    }
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitTypeInsn(int opcode, String type) {
                            if (opcode == Opcodes.NEW && "com/jfoenix/controls/JFXSpinner".equals(type)) {
                                createsSpinner.set(true);
                            }
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return createsSpinner.get();
    }
}
