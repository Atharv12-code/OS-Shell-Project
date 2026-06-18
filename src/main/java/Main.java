import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static String findExecutable(String cmd) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null) return null;

        for (String dir : pathEnv.split(File.pathSeparator)) {
            File file = new File(dir, cmd);
            if (file.exists() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String commandLine = scanner.nextLine();

            if (commandLine.equals("exit")) {
                break;
            }

            if (commandLine.startsWith("echo ")) {
                System.out.println(commandLine.substring(5));
                continue;
            }

            if (commandLine.startsWith("type ")) {
                String cmd = commandLine.substring(5);

                if (cmd.equals("echo") || cmd.equals("exit") || cmd.equals("type")) {
                    System.out.println(cmd + " is a shell builtin");
                } else {
                    String path = findExecutable(cmd);
                    if (path != null) {
                        System.out.println(cmd + " is " + path);
                    } else {
                        System.out.println(cmd + ": not found");
                    }
                }
                continue;
            }

            String[] parts = commandLine.split(" ");
            String executable = findExecutable(parts[0]);

            if (executable != null) {
                List<String> command = new ArrayList<>();
                command.add(executable);
                command.addAll(Arrays.asList(parts).subList(1, parts.length));

                Process process = new ProcessBuilder(command)
                        .inheritIO()
                        .start();

                process.waitFor();
            } else {
                System.out.println(parts[0] + ": command not found");
            }
        }
    }
}