import java.util.Scanner;
import java.util.NoSuchElementException;

public class BowlingGame {
    // One shared Scanner for the whole program (closing it in a method would also close System.in)
    static Scanner input = new Scanner(System.in);

    // Table layout
    static final int NAME_WIDTH = 15;          // max characters for a player name
    static final int FRAME_CELL = 5;           // width of a frame box (frames 1-9)
    static final int TENTH_CELL = 7;           // width of the 10th frame box (3 throws)
    // Scoresheet width: "| name " + 9 frame boxes + 10th box + closing "|"
    static final int SHEET_WIDTH = (NAME_WIDTH + 3) + 9 * (FRAME_CELL + 1) + (TENTH_CELL + 1) + 1;
    static final int BORDER_WIDTH = SHEET_WIDTH; // width of the ===== borders
    static final int LIVE_TABLE_WIDTH = 47;    // width of the live scoreboard header
    static final int FINAL_TABLE_WIDTH = 30;   // width of the final results header

    public static void main(String[] args) {
        try {
            mainMenu();
        } catch (NoSuchElementException e) {
            System.out.println("\nInput ended. Game stopped.");
        } finally {
            input.close();   // runs whether the game finished or not
        }
    }

    // Main menu (void & no parameter)
    public static void mainMenu() {
        System.out.println("       ____                ______  ___ __     \r\n" + //
                "      / __ )____ _      __/ / __ )/ (_) /_____\r\n" + //
                "     / __  / __ \\ | /| / / / __  / / / __/_  /\r\n" + //
                "    / /_/ / /_/ / |/ |/ / / /_/ / / / /_  / /_\r\n" + //
                "   /_____/\\____/|__/|__/_/_____/_/_/\\__/ /___/\r\n");

        System.out.println("-- Welcome to a Bowling Game Score Calculator --");
        System.out.println("");
        inputPlayer(); // call inputPlayer() in mainMenu()
    }

    // Input how many players (1 to 6) and their names, then run the game
    public static void inputPlayer() {
        int totalPlayer = 0;

        while (totalPlayer < 1 || totalPlayer > 6) {
            System.out.print("Total player (max 6): ");
            try {
                totalPlayer = Integer.parseInt(input.nextLine().trim());
            } catch (NumberFormatException e) {
                totalPlayer = 0;   // not a number, so the loop asks again
            }

            if (totalPlayer < 1 || totalPlayer > 6) {
                System.out.println("Please enter a number from 1 to 6.");
            }
        }

        // Input player names
        String[] playerNames = new String[totalPlayer];
        for (int i = 0; i < totalPlayer; i++) {
            System.out.printf("Please enter a name for Player #%d: ", i + 1);
            String name = input.nextLine().trim();
            if (name.isEmpty()) {
                name = "Player " + (i + 1);              // default name
            }
            if (name.length() > NAME_WIDTH) {
                name = name.substring(0, NAME_WIDTH);    // keeps the table aligned
            }
            playerNames[i] = name;
        }

        char[][][] frames = inputFrames(totalPlayer, playerNames); // call inputFrames() in inputPlayer()
        int[] finalScores = calculateScores(frames); // call calculateScores() in inputPlayer()
        displayFinalResults(frames, finalScores, playerNames); // show the final ranking and winner
    }

    // Input every throw of the 10 frames for every player
    // Returns frames[player][frame][throw]
    // Each throw is '0'-'9', '/' (spare), 'X' (strike) or ' ' (no throw)
    public static char[][][] inputFrames(int totalPlayer, String[] playerNames) {
        char[][][] frames = new char[totalPlayer][10][3];
        initializeFrames(frames);

        // Players take turns every frame: P1 frame 1 -> P2 frame 1 -> ... -> P1 frame 2 -> ...
        for (int f = 0; f < 10; f++) {
            for (int p = 0; p < totalPlayer; p++) {
                System.out.printf("%n--- Frame %d | %s ---%n", f + 1, playerNames[p]);
                boolean lastFrame = (f == 9);
                char t1, t2 = ' ', t3 = ' ';

                // Throw 1: 0-9 or X
                t1 = readThrow(f + 1, 1, true, false, 9);

                if (!lastFrame) {
                    // Frame 1-9: a strike ends the frame, otherwise throw again
                    if (t1 != 'X') {
                        t2 = readThrow(f + 1, 2, false, true, 9 - (t1 - '0'));
                    }
                } else {
                    // Frame 10: bonus throw(s) after a strike or a spare
                    if (t1 == 'X') {
                        t2 = readThrow(10, 2, true, false, 9);
                        if (t2 == 'X') {
                            t3 = readThrow(10, 3, true, false, 9);
                        } else {
                            t3 = readThrow(10, 3, false, true, 9 - (t2 - '0'));
                        }
                    } else {
                        t2 = readThrow(10, 2, false, true, 9 - (t1 - '0'));
                        if (t2 == '/') {
                            t3 = readThrow(10, 3, true, false, 9);
                        }
                    }
                }

                frames[p][f][0] = t1;
                frames[p][f][1] = t2;
                frames[p][f][2] = t3;

                displayLiveScores(frames, p, f, playerNames);
            }
        }
        return frames;
    }

    // Fill every throw with a blank value so live scoring can safely ignore future frames.
    public static void initializeFrames(char[][][] frames) {
        for (int p = 0; p < frames.length; p++) {
            for (int f = 0; f < 10; f++) {
                for (int t = 0; t < 3; t++) {
                    frames[p][f][t] = ' ';
                }
            }
        }
    }

    // Read ONE valid throw (keeps asking until the input is valid)
    // allowStrike : 'X' is allowed
    // allowSpare  : '/' is allowed
    // maxPins     : biggest digit allowed (0 - maxPins)
    public static char readThrow(int frame, int throwNo, boolean allowStrike, boolean allowSpare, int maxPins) {
        String options;
        if (maxPins == 0) {
            options = "0";
        } else {
            options = "0-" + maxPins;
        }
        if (allowStrike) {
            options += ", X";
        }
        if (allowSpare) {
            options += ", /";
        }

        while (true) {
            System.out.print("Frame " + frame + ", throw " + throwNo + " (" + options + "): ");
            String line = input.nextLine().trim().toUpperCase();

            if (line.length() == 1) {
                char c = line.charAt(0);
                if (c >= '0' && c <= '0' + maxPins) {
                    return c;
                }
                if (allowStrike && c == 'X') {
                    return c;
                }
                if (allowSpare && c == '/') {
                    return c;
                }
            }
            System.out.println("Invalid input, try again.");
        }
    }

    // Calculate and return the final score for each player.
    // After all 10 frames every bonus is known, so the live scoring
    // method gives the final score too (no need for a second copy of the rules).
    public static int[] calculateScores(char[][][] frames) {
        int[] finalScores = new int[frames.length];
        for (int p = 0; p < frames.length; p++) {
            finalScores[p] = calculateLiveProgress(frames[p])[0];
        }
        return finalScores;
    }

    // Display a ranked live scoreboard after each player completes a frame.
    public static void displayLiveScores(char[][][] frames, int currentPlayer, int currentFrame, String[] playerNames) {
        int totalPlayers = frames.length;
        int[] scores = new int[totalPlayers];
        int[] framesBowled = new int[totalPlayers];
        boolean[] pendingBonus = new boolean[totalPlayers];
        int leaderScore = 0;

        for (int p = 0; p < totalPlayers; p++) {
            int[] progress = calculateLiveProgress(frames[p]);
            scores[p] = progress[0];
            // The Frame column shows how many frames the player has bowled.
            // progress[1] counts only frames whose score is final, which lags
            // behind whenever a strike or spare bonus is still pending.
            framesBowled[p] = countFramesBowled(frames[p]);
            pendingBonus[p] = (progress[2] == 1);

            if (p == 0 || scores[p] > leaderScore) {
                leaderScore = scores[p];
            }
        }

        String title = "=== LIVE SCOREBOARD | After " + playerNames[currentPlayer]
                + ", Frame " + (currentFrame + 1) + " ===";

        System.out.println();
        System.out.println("=".repeat(BORDER_WIDTH));
        System.out.println(centerText(title, BORDER_WIDTH));
        displayScoreSheet(frames, playerNames, currentPlayer);
        System.out.println();
        System.out.printf("%-4s | %-" + NAME_WIDTH + "s | %5s | %5s | %s%n",
                "Rank", "Player", "Frame", "Score", "Status");
        System.out.println("-".repeat(LIVE_TABLE_WIDTH));

        for (int p = 0; p < totalPlayers; p++) {
            int rank = 1;
            for (int other = 0; other < totalPlayers; other++) {
                if (scores[other] > scores[p]) {
                    rank++;
                }
            }

            String marker = (p == currentPlayer) ? " <- current" : "";
            String status;
            if (scores[p] == leaderScore) {
                status = "Leader";   // everyone tied for the top score is a leader
            } else {
                status = (leaderScore - scores[p]) + " behind";
            }
            if (pendingBonus[p]) {
                status += ", bonus pending";
            }

            System.out.printf("%4d | %-" + NAME_WIDTH + "s | %5d | %5d | %s%s%n",
                    rank, playerNames[p], framesBowled[p], scores[p], status, marker);
        }
        System.out.println("=".repeat(BORDER_WIDTH));
        System.out.println();
    }

    // Count how many frames a player has started (first throw already entered).
    public static int countFramesBowled(char[][] playerFrames) {
        int bowled = 0;
        for (int f = 0; f < 10; f++) {
            if (playerFrames[f][0] != ' ') {
                bowled++;
            }
        }
        return bowled;
    }

    // Returns {confirmed score, scored frames, has pending strike/spare bonus}.
    public static int[] calculateLiveProgress(char[][] playerFrames) {
        int[] runningTotals = calculateFrameScores(playerFrames);
        int totalScore = 0;
        int scoredFrames = 0;

        for (int f = 0; f < 10; f++) {
            if (runningTotals[f] >= 0) {
                totalScore = runningTotals[f];
                scoredFrames++;
            }
        }

        // A frame that has been bowled but can't be scored yet is waiting for a bonus.
        boolean pendingBonus = scoredFrames < countFramesBowled(playerFrames);
        return new int[]{totalScore, scoredFrames, pendingBonus ? 1 : 0};
    }

    // Returns the running total after each frame, like the bottom row of a real scoresheet.
    // A frame that can't be scored yet (not bowled, or bonus still pending) is -1.
    public static int[] calculateFrameScores(char[][] playerFrames) {
        int[] runningTotals = new int[10];
        for (int f = 0; f < 10; f++) {
            runningTotals[f] = -1;
        }

        int totalScore = 0;
        for (int frame = 0; frame < 10; frame++) {
            char first = playerFrames[frame][0];
            char second = playerFrames[frame][1];
            char third = playerFrames[frame][2];

            if (first == ' ') {
                break;
            }

            int frameScore;
            if (frame == 9) {
                frameScore = calculateTenthFrameScore(first, second, third);
            } else if (first == 'X') {
                int[] bonusRolls = new int[2];
                if (collectNextRollValues(playerFrames, frame + 1, bonusRolls, 2) < 2) {
                    frameScore = -1;
                } else {
                    frameScore = 10 + bonusRolls[0] + bonusRolls[1];
                }
            } else if (second == '/') {
                int[] bonusRolls = new int[1];
                if (collectNextRollValues(playerFrames, frame + 1, bonusRolls, 1) < 1) {
                    frameScore = -1;
                } else {
                    frameScore = 10 + bonusRolls[0];
                }
            } else if (second != ' ') {
                frameScore = getThrowValue(first, ' ') + getThrowValue(second, first);
            } else {
                frameScore = -1;
            }

            if (frameScore < 0) {
                break;   // later frames can't have a running total yet either
            }
            totalScore += frameScore;
            runningTotals[frame] = totalScore;
        }
        return runningTotals;
    }

    // Draw a scoresheet like the screen at a bowling alley.
    // Top row of each player: throw marks. Bottom row: running total.
    // currentPlayer is marked with "(now)"; pass -1 to mark no one.
    public static void displayScoreSheet(char[][][] frames, String[] playerNames, int currentPlayer) {
        // Border line: +-----------------+-----+ ... +-------+
        StringBuilder border = new StringBuilder("+" + "-".repeat(NAME_WIDTH + 2));
        for (int f = 0; f < 9; f++) {
            border.append("+").append("-".repeat(FRAME_CELL));
        }
        border.append("+").append("-".repeat(TENTH_CELL)).append("+");

        // Header row with frame numbers
        StringBuilder header = new StringBuilder(String.format("| %-" + NAME_WIDTH + "s ", "Player"));
        for (int f = 1; f <= 9; f++) {
            header.append("|").append(centerCell(String.valueOf(f), FRAME_CELL));
        }
        header.append("|").append(centerCell("10", TENTH_CELL)).append("|");

        System.out.println(border);
        System.out.println(header);
        System.out.println(border);

        for (int p = 0; p < frames.length; p++) {
            int[] runningTotals = calculateFrameScores(frames[p]);

            // Row 1: name + throw marks
            StringBuilder marks = new StringBuilder(String.format("| %-" + NAME_WIDTH + "s ", playerNames[p]));
            for (int f = 0; f < 9; f++) {
                char first = frames[p][f][0];
                char second = frames[p][f][1];
                String cell;
                if (first == 'X') {
                    cell = "   X ";                       // strike goes in the right-hand box
                } else {
                    cell = " " + formatMark(first) + " " + formatMark(second) + " ";
                }
                marks.append("|").append(cell);
            }
            marks.append("| ")
                    .append(formatMark(frames[p][9][0])).append(" ")
                    .append(formatMark(frames[p][9][1])).append(" ")
                    .append(formatMark(frames[p][9][2])).append(" |");

            // Row 2: "(now)" marker + running totals
            String tag = (p == currentPlayer) ? "(now)" : "";
            StringBuilder totals = new StringBuilder(String.format("| %-" + NAME_WIDTH + "s ", tag));
            for (int f = 0; f < 9; f++) {
                String value = (runningTotals[f] >= 0) ? String.valueOf(runningTotals[f]) : "";
                totals.append("|").append(centerCell(value, FRAME_CELL));
            }
            String tenth = (runningTotals[9] >= 0) ? String.valueOf(runningTotals[9]) : "";
            totals.append("|").append(centerCell(tenth, TENTH_CELL)).append("|");

            System.out.println(marks);
            System.out.println(totals);
            System.out.println(border);
        }
    }

    // How a throw is written on a scoresheet: a miss (0) is "-", no throw is blank.
    public static char formatMark(char roll) {
        if (roll == '0') {
            return '-';
        }
        return roll;
    }

    // Center text inside a cell of exactly 'width' characters.
    public static String centerCell(String text, int width) {
        int left = (width - text.length()) / 2;
        int right = width - text.length() - left;
        return " ".repeat(left) + text + " ".repeat(right);
    }

    // Score of the 10th frame, or -1 if its bonus throws are not entered yet.
    public static int calculateTenthFrameScore(char first, char second, char third) {
        if (first == 'X') {
            if (second == ' ' || third == ' ') {
                return -1;
            }
            return 10 + getThrowValue(second, first) + getThrowValue(third, second);
        }
        if (second == ' ') {
            return -1;
        }
        if (second == '/') {
            if (third == ' ') {
                return -1;
            }
            return 10 + getThrowValue(third, second);
        }
        return getThrowValue(first, ' ') + getThrowValue(second, first);
    }

    // Collect the pin values of the next rolls after a strike or spare.
    // Returns how many rolls were found (may be fewer than needed if not bowled yet).
    public static int collectNextRollValues(char[][] playerFrames, int startFrame, int[] values, int needed) {
        int count = 0;
        for (int f = startFrame; f < 10 && count < needed; f++) {
            char previous = ' ';
            for (int t = 0; t < 3 && count < needed; t++) {
                char roll = playerFrames[f][t];
                if (roll == ' ') {
                    continue;
                }
                values[count++] = getThrowValue(roll, previous);
                previous = roll;
            }
        }
        return count;
    }

    // Pin value of one throw ('/' needs the previous throw to know how many pins were left).
    public static int getThrowValue(char roll, char previousRoll) {
        if (roll == 'X') {
            return 10;
        }
        if (roll == '/') {
            return 10 - getThrowValue(previousRoll, ' ');
        }
        if (roll >= '0' && roll <= '9') {
            return roll - '0';
        }
        throw new IllegalArgumentException("Invalid throw: '" + roll + "'");
    }

    // Show the final ranking and announce the winner after all 10 frames.
    public static void displayFinalResults(char[][][] frames, int[] finalScores, String[] playerNames) {
        int totalPlayers = finalScores.length;

        System.out.println();
        System.out.println("=".repeat(BORDER_WIDTH));
        System.out.println(centerText("=== FINAL RESULTS ===", BORDER_WIDTH));
        displayScoreSheet(frames, playerNames, -1);
        System.out.println();
        System.out.printf("%-4s | %-" + NAME_WIDTH + "s | %5s%n", "Rank", "Player", "Score");
        System.out.println("-".repeat(FINAL_TABLE_WIDTH));

        for (int p = 0; p < totalPlayers; p++) {
            int rank = 1;
            for (int other = 0; other < totalPlayers; other++) {
                if (finalScores[other] > finalScores[p]) {
                    rank++;
                }
            }

            String tag = (rank == 1) ? " <- WINNER" : "";
            System.out.printf("%4d | %-" + NAME_WIDTH + "s | %5d%s%n", rank, playerNames[p], finalScores[p], tag);
        }
        System.out.println("=".repeat(BORDER_WIDTH));
        System.out.println();

        // Find the highest score and how many players share it (ties).
        int best = finalScores[0];
        int winners = 1;
        for (int p = 1; p < totalPlayers; p++) {
            if (finalScores[p] > best) {
                best = finalScores[p];
                winners = 1;
            } else if (finalScores[p] == best) {
                winners++;
            }
        }

        if (winners == 1) {
            for (int p = 0; p < totalPlayers; p++) {
                if (finalScores[p] == best) {
                    System.out.printf("Winner: %s with %d points!%n", playerNames[p], best);
                }
            }
        } else {
            StringBuilder names = new StringBuilder();
            for (int p = 0; p < totalPlayers; p++) {
                if (finalScores[p] == best) {
                    if (names.length() > 0) {
                        names.append(", ");
                    }
                    names.append(playerNames[p]);
                }
            }
            System.out.println("It's a tie! " + names + " with " + best + " points!");
        }
    }

    // Center text within a given width by adding spaces on the left.
    public static String centerText(String text, int width) {
        int padding = (width - text.length()) / 2;
        if (padding < 0) {
            padding = 0;
        }
        return " ".repeat(padding) + text;
    }
}