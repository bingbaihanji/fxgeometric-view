package com.bingbaihanji.sunsen.api.processor;

import com.bingbaihanji.sunsen.api.SunsenVersion;
import org.junit.jupiter.api.Test;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class PluginDescriptorProcessorTest {

    @Test
    void generatesPluginJsonWithMappingsAndPermissions() throws Exception {
        Path workDir = Files.createTempDirectory("sunsen-processor-test");
        Path sourceDir = Files.createDirectories(workDir.resolve("src"));
        Path classesDir = Files.createDirectories(workDir.resolve("classes"));
        Path source = sourceDir.resolve("DemoPlugin.java");
        Files.writeString(source, """
                package com.example.demo;

                import com.bingbaihanji.sunsen.api.annotation.Plugin;

                @Plugin(
                        id = "com.example.demo",
                        name = "Demo Plugin",
                        description = "Demo description",
                        version = "1.0.0",
                        packagePrefixes = "com.example.demo",
                        permissions = {"event:publish"},
                        mappings = @Plugin.KeyValue(key = "greeting.suffix", value = "-demo")
                )
                public class DemoPlugin {
                }
                """);

        CompileResult result = compile(source, classesDir, workDir);
        assertTrue(result.success(), () -> "compile should succeed: " + result.messages());
        Path generated = classesDir.resolve("META-INF/plugin.json");
        assertTrue(Files.exists(generated), "processor should generate META-INF/plugin.json");
        String json = Files.readString(generated);
        assertTrue(json.contains("\"id\": \"com.example.demo\""));
        assertTrue(json.contains("\"name\": \"Demo Plugin\""));
        assertTrue(json.contains("\"version\": \"1.0.0\""));
        assertTrue(json.contains("\"mainClass\": \"com.example.demo.DemoPlugin\""));
        assertTrue(json.contains("\"apiVersion\": \"" + SunsenVersion.API_VERSION + "\""));
        assertTrue(json.contains("\"greeting.suffix\": \"-demo\""));
        assertTrue(json.contains("\"event:publish\""));
    }

    @Test
    void duplicateMappingKeyFailsCompilation() throws Exception {
        Path workDir = Files.createTempDirectory("sunsen-processor-error-test");
        Path sourceDir = Files.createDirectories(workDir.resolve("src"));
        Path classesDir = Files.createDirectories(workDir.resolve("classes"));
        Path source = sourceDir.resolve("BadPlugin.java");
        Files.writeString(source, """
                package com.example.bad;

                import com.bingbaihanji.sunsen.api.annotation.Plugin;

                @Plugin(
                        id = "com.example.bad",
                        name = "Bad",
                        version = "1.0.0",
                        packagePrefixes = "com.example.bad",
                        mappings = {
                                @Plugin.KeyValue(key = "dup", value = "1"),
                                @Plugin.KeyValue(key = "dup", value = "2")
                        }
                )
                public class BadPlugin {
                }
                """);

        CompileResult result = compile(source, classesDir, workDir);
        assertFalse(result.success());
        assertTrue(result.messages().contains("重复 key"), result::messages);
        assertFalse(Files.exists(classesDir.resolve("META-INF/plugin.json")));
    }

    private CompileResult compile(Path source, Path classesDir, Path workDir) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "JDK compiler is required");
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, Locale.ROOT, null)) {
            Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjects(source);
            List<String> options = List.of(
                    "-d", classesDir.toString(),
                    "-s", Files.createDirectories(workDir.resolve("generated")).toString(),
                    "-classpath", System.getProperty("java.class.path"),
                    "-processor", PluginDescriptorProcessor.class.getName()
            );
            boolean success = compiler.getTask(null, fileManager, diagnostics, options, null, units).call();
            String messages = diagnostics.getDiagnostics().stream()
                    .map(d -> d.getKind() + ": " + d.getMessage(Locale.ROOT))
                    .reduce("", (a, b) -> a + b + "\n");
            return new CompileResult(success, messages);
        }
    }

    private record CompileResult(boolean success, String messages) {
    }
}
