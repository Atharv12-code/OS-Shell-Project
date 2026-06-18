import java.io.File;
import java.util.Scanner;

public class Main {

    private static String findExecutable(String cmd) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null) {
            return null;
        }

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

        File currentDirectory = new File(System.getProperty("user.dir"));

        while (true) {
            System.out.print("$ ");
            String commandLine = scanner.nextLine();

            // exit
            if (commandLine.equals("exit")) {
                break;
            }

            // pwd
            if (commandLine.equals("pwd")) {
                System.out.println(currentDirectory.getCanonicalPath());
                continue;
            }

            // cd
            if (commandLine.startsWith("cd ")) {
                String path = commandLine.substring(3);

                File target;

                if (new File(path).isAbsolute()) {
                    target = new File(path);
                } else {
                    target = new File(currentDirectory, path);
                }

                target = target.getCanonicalFile();

                if (target.exists() && target.isDirectory()) {
                    currentDirectory = target;
                } else {
                    System.out.println("cd: " + path + ": No such file or directory");
                }

                continue;
            }

            // echo
            if (commandLine.startsWith("echo ")) {
                System.out.println(commandLine.substring(5));
                continue;
            }

            // type
            if (commandLine.startsWith("type ")) {
                String cmd = commandLine.substring(5);

                if (cmd.equals("echo")
                        || cmd.equals("exit")
                        || cmd.equals("type")
                        || cmd.equals("pwd")
                        || cmd.equals("cd")) {

                    System.out.println(cmd + " is a shell builtin");
                } else {
                    String executable = findExecutable(cmd);

                    if (executable != null) {
                        System.out.println(cmd + " is " + executable);
                    } else {
                        System.out.println(cmd + ": not found");
                    }
                }

                continue;
            }

            // external command
            String[] parts = commandLine.split(" ");
            String executable = findExecutable(parts[0]);

            if (executable != null) {
                Process process = new ProcessBuilder(parts)
                        .directory(currentDirectory)
                        .inheritIO()
                        .start();

                process.waitFor();
            } else {
                System.out.println(parts[0] + ": command not found");
            }
        }

        scanner.close();
    }
}