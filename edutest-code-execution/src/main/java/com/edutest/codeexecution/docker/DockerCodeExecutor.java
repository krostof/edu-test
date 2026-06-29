package com.edutest.codeexecution.docker;

import com.edutest.codeexecution.ExecutionReport;
import com.edutest.codeexecution.TestCaseRunResult;
import com.edutest.codeexecution.config.CodeExecutionProperties;
import com.edutest.codeexecution.runners.LanguageRunner;
import com.edutest.codeexecution.runners.LanguageRunnerRegistry;
import com.edutest.codeexecution.runners.RunCommand;
import com.edutest.codeexecution.runners.UnsupportedLanguageException;
import com.edutest.persistence.entity.assignment.coding.TestCaseEntity;
import com.edutest.persistence.entity.code.CompilationStatusEnum;
import com.edutest.persistence.entity.code.ExecutionStatusEnum;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.command.ExecCreateCmdResponse;
import com.github.dockerjava.api.command.InspectContainerResponse;
import com.github.dockerjava.api.exception.NotFoundException;
import com.github.dockerjava.api.model.Frame;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.StreamType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class DockerCodeExecutor {

    private static final String CONTAINER_LABEL_KEY = "edutest";
    private static final String CONTAINER_LABEL_VALUE = "code-submission";
    private static final String WORKSPACE_DIR = "/workspace";

    private final DockerClient dockerClient;
    private final LanguageRunnerRegistry runnerRegistry;
    private final CodeExecutionProperties properties;

    public ExecutionReport execute(String sourceCode,
                                   String language,
                                   List<TestCaseEntity> testCases,
                                   Integer timeLimitMs,
                                   Integer memoryLimitMb) {

        if (!properties.isEnabled()) {
            return ExecutionReport.systemError("Code execution is disabled by configuration");
        }

        long perTestTimeout = timeLimitMs != null && timeLimitMs > 0
                ? timeLimitMs : properties.getDefaultTimeMs();
        int memMb = memoryLimitMb != null && memoryLimitMb > 0
                ? memoryLimitMb : properties.getDefaultMemoryMb();

        LanguageRunner runner;
        try {
            runner = runnerRegistry.resolve(language);
        } catch (UnsupportedLanguageException e) {
            return ExecutionReport.systemError(e.getMessage());
        }

        RunCommand runCommand = runner.buildRunCommand(memMb);
        String containerId = null;

        try {
            containerId = createContainer(runCommand, memMb);
            dockerClient.startContainerCmd(containerId).exec();
            writeSourceFile(containerId, runCommand.getSourceFilename(), sourceCode);

            if (runCommand.requiresCompilation()) {
                ExecResult compile = execInContainer(
                        containerId, runCommand.getCompileCmd(), null, properties.getGlobalTimeoutMs());
                if (compile.timedOut) {
                    return ExecutionReport.builder()
                            .compilationStatus(CompilationStatusEnum.TIMEOUT)
                            .compilationError("Compilation timed out")
                            .executionStatus(ExecutionStatusEnum.NOT_EXECUTED)
                            .testCaseResults(List.of())
                            .maxExecutionTimeMs(0L)
                            .build();
                }
                if (compile.exitCode != 0) {
                    String err = truncate(compile.stderr.isEmpty() ? compile.stdout : compile.stderr,
                            properties.getOutputLimitChars());
                    return ExecutionReport.compilationFailed(err);
                }
            }

            return runTestCases(containerId, runCommand, testCases, perTestTimeout);

        } catch (Exception e) {
            log.error("Docker execution failed", e);
            return ExecutionReport.systemError("Docker error: " + e.getMessage());
        } finally {
            if (containerId != null) {
                removeContainer(containerId);
            }
        }
    }

    private String createContainer(RunCommand runCommand, int memoryLimitMb) {
        long memBytes = memoryLimitMb * 1024L * 1024L;
        Map<String, String> tmpfs = new HashMap<>();
        tmpfs.put("/tmp", "rw,size=64m,exec");
        tmpfs.put(WORKSPACE_DIR, "rw,size=32m,exec");

        HostConfig hostConfig = HostConfig.newHostConfig()
                .withMemory(memBytes)
                .withMemorySwap(memBytes)
                .withCpuCount(1L)
                .withPidsLimit(64L)
                .withNetworkMode("none")
                .withReadonlyRootfs(properties.isReadonlyRootfs())
                .withTmpFs(tmpfs)
                .withAutoRemove(false);

        CreateContainerResponse response = dockerClient.createContainerCmd(runCommand.getImage())
                .withHostConfig(hostConfig)
                .withWorkingDir(WORKSPACE_DIR)
                .withUser("nobody")
                .withLabels(Map.of(CONTAINER_LABEL_KEY, CONTAINER_LABEL_VALUE))
                .withName("edutest-exec-" + UUID.randomUUID())
                .withCmd("sleep", String.valueOf(Math.max(60, properties.getGlobalTimeoutMs() / 1000)))
                .withTty(false)
                .withAttachStdout(true)
                .withAttachStderr(true)
                .exec();

        return response.getId();
    }

    private void writeSourceFile(String containerId, String filename, String sourceCode) {
        // Kod źródłowy podajemy jako stdin — execInContainer koduje go base64 i wstrzykuje przez pipe
        // (jedyny punkt kodowania w tej klasie). `cat > target` zapisuje go do tmpfs /workspace.
        // Uruchamiamy jako root: /workspace jest montowane 0755 jako root; domyślny `nobody` nie zapisze.
        // Kompilacja/uruchomienie nadal jako nobody — kod studenta pozostaje nieuprzywilejowany.
        String target = WORKSPACE_DIR + "/" + filename;
        ExecResult result = execInContainer(
                containerId,
                new String[]{"sh", "-c", "cat > " + target},
                sourceCode,
                properties.getGlobalTimeoutMs(),
                "root");
        if (result.exitCode != 0) {
            throw new RuntimeException(
                    "Failed to write source file (exit " + result.exitCode + "): " + result.stderr);
        }
    }

    private ExecutionReport runTestCases(String containerId,
                                         RunCommand runCommand,
                                         List<TestCaseEntity> testCases,
                                         long perTestTimeoutMs) {
        List<TestCaseRunResult> results = new ArrayList<>();
        long maxExecMs = 0L;

        for (TestCaseEntity tc : testCases) {
            ExecResult run = execInContainer(containerId, runCommand.getRunCmd(), tc.getInputData(), perTestTimeoutMs);
            TestCaseRunResult result = toRunResult(tc, run, perTestTimeoutMs);
            results.add(result);
            if (result.getExecutionTimeMs() > maxExecMs) {
                maxExecMs = result.getExecutionTimeMs();
            }
        }

        return ExecutionReport.builder()
                .compilationStatus(runCommand.requiresCompilation()
                        ? CompilationStatusEnum.SUCCESS : CompilationStatusEnum.NOT_COMPILED)
                .executionStatus(overallStatus(results))
                .testCaseResults(results)
                .maxExecutionTimeMs(maxExecMs)
                .build();
    }

    private TestCaseRunResult toRunResult(TestCaseEntity tc, ExecResult run, long perTestTimeoutMs) {
        String actualOutput = truncate(run.stdout, properties.getOutputLimitChars());
        String errorMessage = null;
        boolean passed = false;

        if (run.timedOut) {
            errorMessage = "Time limit exceeded (" + perTestTimeoutMs + " ms)";
        } else if (run.oomKilled) {
            errorMessage = "Memory limit exceeded";
        } else if (run.exitCode != 0) {
            errorMessage = truncate(run.stderr.isEmpty() ? "Exit code " + run.exitCode : run.stderr,
                    properties.getOutputLimitChars());
        } else {
            passed = matches(tc.getExpectedOutput(), run.stdout);
        }

        return TestCaseRunResult.builder()
                .testCaseId(tc.getId())
                .passed(passed)
                .actualOutput(actualOutput)
                .errorMessage(errorMessage)
                .executionTimeMs(run.durationMs)
                .timedOut(run.timedOut)
                .outOfMemory(run.oomKilled)
                .build();
    }

    private static ExecutionStatusEnum overallStatus(List<TestCaseRunResult> results) {
        for (TestCaseRunResult r : results) {
            if (r.isTimedOut()) {
                return ExecutionStatusEnum.TIME_LIMIT_EXCEEDED;
            }
            if (r.isOutOfMemory()) {
                return ExecutionStatusEnum.MEMORY_LIMIT_EXCEEDED;
            }
            if (!r.isPassed() && r.getErrorMessage() != null) {
                return ExecutionStatusEnum.RUNTIME_ERROR;
            }
        }
        return ExecutionStatusEnum.SUCCESS;
    }

    private ExecResult execInContainer(String containerId, String[] cmd, String stdin, long timeoutMs) {
        return execInContainer(containerId, cmd, stdin, timeoutMs, null);
    }

    private ExecResult execInContainer(String containerId, String[] cmd, String stdin, long timeoutMs,
                                       String userOverride) {
        long limitSeconds = Math.max(1, (timeoutMs + 999) / 1000);
        String runPart = "timeout -s KILL " + limitSeconds + " " + joinForShell(cmd);
        String shellCmd = stdin != null
                ? "echo '" + Base64.getEncoder().encodeToString(stdin.getBytes(StandardCharsets.UTF_8))
                  + "' | base64 -d | " + runPart
                : runPart;
        String[] effectiveCmd = new String[]{"sh", "-c", shellCmd};

        var execCmd = dockerClient.execCreateCmd(containerId)
                .withCmd(effectiveCmd)
                .withAttachStdout(true)
                .withAttachStderr(true);
        if (userOverride != null) {
            execCmd = execCmd.withUser(userOverride);
        }
        ExecCreateCmdResponse exec = execCmd.exec();

        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();

        ResultCallback.Adapter<Frame> callback = new ResultCallback.Adapter<>() {
            @Override
            public void onNext(Frame frame) {
                try {
                    if (frame.getStreamType() == StreamType.STDERR) {
                        stderr.write(frame.getPayload());
                    } else {
                        stdout.write(frame.getPayload());
                    }
                } catch (Exception ignore) {
                }
            }
        };

        long start = System.currentTimeMillis();
        boolean finished;
        try {
            dockerClient.execStartCmd(exec.getId()).exec(callback);
            finished = callback.awaitCompletion(timeoutMs + 5_000, TimeUnit.MILLISECONDS);
            if (!finished) {
                try {
                    callback.close();
                } catch (Exception ignore) {
                }
            }
        } catch (Exception e) {
            return new ExecResult(stdout.toString(StandardCharsets.UTF_8),
                    stderr.toString(StandardCharsets.UTF_8),
                    -1, System.currentTimeMillis() - start, true, false);
        }

        long duration = System.currentTimeMillis() - start;

        Long exitCode = null;
        try {
            exitCode = dockerClient.inspectExecCmd(exec.getId()).exec().getExitCodeLong();
        } catch (Exception ignore) {
        }

        boolean oom = false;
        try {
            InspectContainerResponse.ContainerState state =
                    dockerClient.inspectContainerCmd(containerId).exec().getState();
            if (Boolean.TRUE.equals(state.getOOMKilled())) {
                oom = true;
            }
        } catch (Exception ignore) {
        }

        int code = exitCode != null ? exitCode.intValue() : -1;
        boolean timedOut = !finished
                || (!oom && code != 0 && duration >= limitSeconds * 1000L);

        return new ExecResult(stdout.toString(StandardCharsets.UTF_8),
                stderr.toString(StandardCharsets.UTF_8),
                code, duration, timedOut, oom);
    }

    private void removeContainer(String containerId) {
        try {
            dockerClient.removeContainerCmd(containerId).withForce(true).exec();
        } catch (NotFoundException ignore) {
        } catch (Exception e) {
            log.warn("Failed to remove container {}: {}", containerId, e.getMessage());
        }
    }

    private static boolean matches(String expected, String actual) {
        if (expected == null && actual == null) return true;
        if (expected == null || actual == null) return false;
        return expected.trim().equals(actual.trim());
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String joinForShell(String[] cmd) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cmd.length; i++) {
            if (i > 0) sb.append(' ');
            sb.append('\'').append(cmd[i].replace("'", "'\\''")).append('\'');
        }
        return sb.toString();
    }

    private record ExecResult(String stdout, String stderr, int exitCode, long durationMs,
                              boolean timedOut, boolean oomKilled) {
    }
}
