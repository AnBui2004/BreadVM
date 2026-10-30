package hey.bread.vm.manager;

import android.content.Context;

import hey.bread.vm.R;

public class SafetyManager {
    public static final int UNKNOWN = -1;
    public static final int VALID = 0;

    public static final int INVALID_COMMAND_CONTAIN_SHELL_EXPANSION = 1;
    public static final int INVALID_COMMAND_CONTAIN_REDIRECTION = 2;
    public static final int INVALID_COMMAND_CONTAIN_VERTICAL_BARS = 3;
    public static final int INVALID_COMMAND_CONTAIN_SEMICOLON = 4;
    public static final int INVALID_COMMAND_CONTAIN_MULTIPLE_LINES = 5;
    public static final int INVALID_COMMAND_CONTAIN_AMP = 6;
    public static final int INVALID_COMMAND_NOT_QEMU = 7;

    public static int checkCommand(String command) {
        if (command == null || command.isEmpty()) return UNKNOWN;

        // The command is written to a bash shell's stdin, so characters that
        // trigger shell expansion, redirection, or process substitution let a
        // crafted VM config execute arbitrary code even though the blacklist
        // below only rejects & \n ; |.
        String shellMetaCharacters = "$`><";
        if (command.contains(shellMetaCharacters.substring(0, 1))
                || command.contains(shellMetaCharacters.substring(1, 2))) {
            return INVALID_COMMAND_CONTAIN_SHELL_EXPANSION;
        }
        if (command.contains(shellMetaCharacters.substring(2, 3))
                || command.contains(shellMetaCharacters.substring(3, 4))) {
            return INVALID_COMMAND_CONTAIN_REDIRECTION;
        }

        if (!command.startsWith("qemu")) return INVALID_COMMAND_NOT_QEMU;
        if (command.contains("&")) return INVALID_COMMAND_CONTAIN_AMP;
        if (command.contains("\n")) return INVALID_COMMAND_CONTAIN_MULTIPLE_LINES;
        if (command.contains(";")) return INVALID_COMMAND_CONTAIN_SEMICOLON;
        if (command.contains("|")) return INVALID_COMMAND_CONTAIN_VERTICAL_BARS;

        return VALID;
    }

    public static String getReason(Context context, int code) {
        return switch (code) {
            case INVALID_COMMAND_CONTAIN_SHELL_EXPANSION ->
                    context.getString(R.string.command_are_not_allowed_to_contain_shell_expansion);
            case INVALID_COMMAND_CONTAIN_REDIRECTION ->
                    context.getString(R.string.command_are_not_allowed_to_contain_redirection);
            case INVALID_COMMAND_CONTAIN_VERTICAL_BARS ->
                    context.getString(R.string.command_are_not_allowed_to_contain_vertical_bars);
            case INVALID_COMMAND_CONTAIN_SEMICOLON ->
                    context.getString(R.string.command_are_not_allowed_to_contain_semicolons);
            case INVALID_COMMAND_CONTAIN_MULTIPLE_LINES ->
                    context.getString(R.string.command_are_not_allowed_to_contain_multiple_lines);
            case INVALID_COMMAND_CONTAIN_AMP ->
                    context.getString(R.string.command_are_not_allowed_to_contain_amp);
            case INVALID_COMMAND_NOT_QEMU ->
                    context.getString(R.string.not_the_command_to_run_qemu);
            default -> context.getString(R.string.unknow);
        };
    }
}
