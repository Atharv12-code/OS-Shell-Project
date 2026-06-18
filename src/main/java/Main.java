import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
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

    private static String[] parseCommand(String input) {
        List<String> args = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (inDoubleQuotes && c == '\\') {
                if (i + 1 < input.length()) {
                    char next = input.charAt(i + 1);

                    if (next == '"' || next == '\\') {
                        current.append(next);
                        i++;
                    } else {
                        current.append('\\');
                    }
                } else {
                    current.append('\\');
                }
            } else if (!inSingleQuotes && !inDoubleQuotes && c == '\\') {
                if (i + 1 < input.length()) {
                    current.append(input.charAt(i + 1));
                    i++;
                }
            } else if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
            } else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
            } else if (Character.isWhitespace(c)
                    && !inSingleQuotes
                    && !inDoubleQuotes) {

                if (current.length() > 0) {
                    args.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }

        if (current.length() > 0) {
            args.add(current.toString());
        }

        return args.toArray(new String[0]);
    }

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        File currentDirectory = new File(System.getProperty("user.dir"));

        while (true) {
            System.out.print("$ ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String commandLine = scanner.nextLine();
            String[] parts = parseCommand(commandLine);

            if (parts.length == 0) {
                continue;
            }

            // Handle > and 1>
            String redirectFile = null;
            List<String> commandParts = new ArrayList<>();

            for (int i = 0; i < parts.length; i++) {
                if (parts[i].equals(">") || parts[i].equals("1>")) {
                    if (i + 1 < parts.length) {
                        redirectFile = parts[i + 1];
                    }
                    break;
                }
                commandParts.add(parts[i]);
            }

            parts = commandParts.toArray(new String[0]);

            if (parts.length == 0) {
                continue;
            }

            // exit
            if (parts[0].equals("exit")) {
                break;
            }

            // pwd
            if (parts[0].equals("pwd")) {
                String output = currentDirectory.getCanonicalPath();

                if (redirectFile != null) {
                    try (PrintWriter pw = new PrintWriter(new FileWriter(redirectFile))) {
                        pw.println(output);
                    }
                } else {
                    System.out.println(output);
                }
                continue;
            }

            // cd
            if (parts[0].equals("cd")) {
                if (parts.length < 2) {
                    continue;
                }

                String path = parts[1];

                if (path.equals("~")) {
                    path = System.getenv("HOME");
                }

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
                    System.out.println("cd: " + parts[1] + ": No such file or directory");
                }

                continue;
            }

            // echo
            if (parts[0].equals("echo")) {
                StringBuilder output = new StringBuilder();

                for (int i = 1; i < parts.length; i++) {
                    if (i > 1) {
                        output.append(" ");
                    }
                    output.append(parts[i]);
                }

                if (redirectFile != null) {
                    try (PrintWriter pw = new PrintWriter(new FileWriter(redirectFile))) {
                        pw.println(output);
                    }
                } else {
                    System.out.println(output);
                }

                continue;
            }

            // type
            if (parts[0].equals("type")) {
                if (parts.length < 2) {
                    continue;
                }

                String cmd = parts[1];
                String output;

                if (cmd.equals("echo")
                        || cmd.equals("exit")
                        || cmd.equals("type")
                        || cmd.equals("pwd")
                        || cmd.equals("cd")) {

                    output = cmd + " is a shell builtin";
                } else {
                    String executable = findExecutable(cmd);

                    if (executable != null) {
                        output = cmd + " is " + executable;
                    } else {
                        output = cmd + ": not found";
                    }
                }

                if (redirectFile != null) {
                    try (PrintWriter pw = new PrintWriter(new FileWriter(redirectFile))) {
                        pw.println(output);
                    }
                } else {
                    System.out.println(output);
                }

                continue;
            }

            // External command
            String executable = findExecutable(parts[0]);

            if (executable != null) {
                ProcessBuilder pb = new ProcessBuilder(parts);
                pb.directory(currentDirectory);

                if (redirectFile != null) {
                    pb.redirectOutput(new File(redirectFile));
                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                } else {
                    pb.inheritIO();
                }

                Process process = pb.start();
                process.waitFor();
            } else {
                System.out.println(parts[0] + ": command not found");
            }
        }

        scanner.close();
    }
} 