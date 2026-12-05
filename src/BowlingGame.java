/*
 * ============================================================================
 *  Program     : BowlingGame.java
 *  Title       : Bowling Game Score Calculator
 *  Team Members:
 *      1. Ahmad Syahmi Bin Jamaludin
 *      2. Adam Luqman Bin Hasmawi
 *      3. Ahmad Ifwat Haziq Bin Mohd Zabidin
 *      4. Adam Mukhriez Shah Bin Shah Rizailli
 *      5. Muhammad Zulhifdzan Bin Abdul Razak
 *  Date        : 5 December 2026
 *  Version     : 1.0
 * ============================================================================
 *
 *  DESCRIPTION
 *  A console program that keeps score for a ten-pin bowling game with 1 to 6
 *  players. Players enter their names, then take turns entering each throw.
 *  After every turn a bowling-alley style scoresheet and a ranked live
 *  scoreboard are shown. When all 10 frames are done, the final results and
 *  the winner (or a tie) are announced.
 *
 *  INPUT FORMAT (one throw per line)
 *    0-9  : number of pins knocked down
 *    X    : strike (all 10 pins on the first throw of a frame)
 *    /    : spare  (the remaining pins on the second throw of a frame)
 *
 *  SCORING RULES
 *    - Open frame : pins knocked down in the two throws
 *    - Spare      : 10 + pins from the next 1 throw
 *    - Strike     : 10 + pins from the next 2 throws
 *    - Frame 10   : a strike or spare earns bonus throw(s) in the same frame
 *    - Maximum score is 300 (12 strikes in a row)
 *
 *  DATA STRUCTURE
 *    frames[player][frame][throw] (char)
 *      player : 0 to (number of players - 1)
 *      frame  : 0 to 9
 *      throw  : 0 to 2 (the third throw is only used in frame 10)
 *    Each throw is '0'-'9', 'X', '/' or ' ' (not thrown yet).
 *
 *  PROGRAM FLOW (modules)
 *    main()
 *     └─ mainMenu()                  show title banner
 *         └─ inputPlayer()           read player count and names
 *             ├─ inputFrames()       read every throw, show live scores
 *             │   ├─ readThrow()           validate one throw
 *             │   └─ displayLiveScores()   score sheet + ranking table
 *             ├─ calculateScores()   final score of each player
 *             └─ displayFinalResults()     final sheet, ranking, winner
 *
 *  EXCEPTION HANDLING
 *    - NumberFormatException  : non-numeric player count is asked again
 *    - NoSuchElementException : input ends early (Ctrl+D / Ctrl+Z), the game
 *                               stops cleanly instead of crashing
 *    - IllegalArgumentException : thrown if an invalid throw character ever
 *                               reaches the scoring code (defensive check)
 *
 *  REQUIREMENTS
 *    Java 11 or newer (uses String.repeat)
 * ============================================================================
 */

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

    /**
     * Program entry point. Starts the game and makes sure the Scanner is
     * always closed, even if the input ends before the game is finished.
     *
     * @param args command-line arguments (not used)
     */
    public static void main(String[] args) {
        try {
            mainMenu();
        } catch (NoSuchElementException e) {
            System.out.println("\nInput ended. Game stopped.");
        } finally {
            input.close();   // runs whether the game finished or not
        }
    }

    /**
     * Main menu. Prints the title banner and welcome message, then starts
     * player setup.
     */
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

    /**
     * Reads the number of players (1 to 6) and each player's name, then runs
     * the game from start to finish: input frames, calculate scores, show
     * final results.
     * An empty name becomes "Player N"; names longer than NAME_WIDTH are cut
     * so the tables stay aligned.
     */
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

    /**
     * Reads every throw of all 10 frames for every player. Players take turns
     * frame by frame, and the live scoreboard is shown after each turn.
     * Frames 1-9 end after a strike or two throws; frame 10 gives bonus
     * throw(s) after a strike or spare.
     *
     * @param totalPlayer number of players
     * @param playerNames name of each player
     * @return frames[player][frame][throw], each throw '0'-'9', 'X', '/' or ' '
     */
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

    /**
     * Fills every throw with a blank (' ') so live scoring can tell which
     * throws have not been entered yet.
     *
     * @param frames the frames array to initialise
     */
    public static void initializeFrames(char[][][] frames) {
        for (int p = 0; p < frames.length; p++) {
            for (int f = 0; f < 10; f++) {
                for (int t = 0; t < 3; t++) {
                    frames[p][f][t] = ' ';
                }
            }
        }
    }

    /**
     * Reads ONE valid throw from the user, asking again until the input is
     * valid. The prompt shows which inputs are allowed for this throw.
     *
     * @param frame       frame number shown in the prompt (1-10)
     * @param throwNo     throw number shown in the prompt (1-3)
     * @param allowStrike true if 'X' is allowed
     * @param allowSpare  true if '/' is allowed
     * @param maxPins     biggest digit allowed (0 to maxPins)
     * @return the throw as '0'-'9', 'X' or '/'
     */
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

    /**
     * Calculates the final score of each player. After all 10 frames every
     * bonus is known, so the live scoring method gives the final score too
     * (no need for a second copy of the scoring rules).
     *
     * @param frames all throws of all players
     * @return final score of each player, in player order
     */
    public static int[] calculateScores(char[][][] frames) {
        int[] finalScores = new int[frames.length];
        for (int p = 0; p < frames.length; p++) {
            finalScores[p] = calculateLiveProgress(frames[p])[0];
        }
        return finalScores;
    }

    /**
     * Displays the live scoreboard after a player completes a frame: the
     * bowling score sheet, then a ranking table with each player's frames
     * bowled, current score and status (leader, points behind, bonus pending).
     *
     * @param frames        all throws entered so far
     * @param currentPlayer index of the player who just bowled
     * @param currentFrame  index of the frame just bowled (0-9)
     * @param playerNames   name of each player
     */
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

    /**
     * Counts how many frames a player has started (first throw entered).
     *
     * @param playerFrames one player's frames [frame][throw]
     * @return number of frames bowled (0-10)
     */
    public static int countFramesBowled(char[][] playerFrames) {
        int bowled = 0;
        for (int f = 0; f < 10; f++) {
            if (playerFrames[f][0] != ' ') {
                bowled++;
            }
        }
        return bowled;
    }

    /**
     * Summarises a player's progress for the live scoreboard. Only frames
     * whose score is final are counted in the score.
     *
     * @param playerFrames one player's frames [frame][throw]
     * @return {confirmed score, scored frames, 1 if a strike/spare bonus is pending else 0}
     */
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

    /**
     * Calculates the running total after each frame, like the bottom row of
     * a real score sheet. Applies the open frame, spare and strike rules.
     *
     * @param playerFrames one player's frames [frame][throw]
     * @return running total for frames 1-10; -1 for a frame that can't be
     *         scored yet (not bowled, or bonus still pending)
     */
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

    /**
     * Draws a score sheet like the screen at a bowling alley. Each player has
     * two rows: throw marks on top, running totals underneath. Strikes go in
     * the right-hand box and misses are shown as '-'.
     *
     * @param frames        all throws entered so far
     * @param playerNames   name of each player
     * @param currentPlayer index of the player to mark with "(now)"; -1 for none
     */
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

    /**
     * Converts a throw to how it is written on a score sheet:
     * a miss ('0') becomes '-', everything else is unchanged.
     *
     * @param roll the throw character
     * @return the character to display
     */
    public static char formatMark(char roll) {
        if (roll == '0') {
            return '-';
        }
        return roll;
    }

    /**
     * Centers text inside a table cell, padding both sides with spaces.
     *
     * @param text  the text to center
     * @param width exact width of the cell
     * @return the text padded to exactly 'width' characters
     */
    public static String centerCell(String text, int width) {
        int left = (width - text.length()) / 2;
        int right = width - text.length() - left;
        return " ".repeat(left) + text + " ".repeat(right);
    }

    /**
     * Calculates the score of the 10th frame, including its bonus throws.
     *
     * @param first  first throw
     * @param second second throw
     * @param third  third (bonus) throw, ' ' if not earned
     * @return the frame score, or -1 if throws are still missing
     */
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

    /**
     * Collects the pin values of the next throws after a strike or spare,
     * which are needed for the bonus.
     *
     * @param playerFrames one player's frames [frame][throw]
     * @param startFrame   frame to start looking from
     * @param values       array to fill with the pin values found
     * @param needed       how many throws are needed (1 for spare, 2 for strike)
     * @return how many throws were found (fewer than needed if not bowled yet)
     */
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

    /**
     * Converts one throw to the number of pins knocked down.
     * A spare needs the previous throw to know how many pins were left.
     *
     * @param roll         the throw ('0'-'9', 'X' or '/')
     * @param previousRoll the throw before it (used only for '/')
     * @return pins knocked down (0-10)
     * @throws IllegalArgumentException if roll is not a valid throw character
     */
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

    /**
     * Shows the final results after all 10 frames: the full score sheet, the
     * final ranking, and the winner. If players share the top score, a tie
     * is announced with all their names.
     *
     * @param frames      all throws of all players
     * @param finalScores final score of each player
     * @param playerNames name of each player
     */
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

    /**
     * Centers a title within a given width by adding spaces on the left.
     *
     * @param text  the text to center
     * @param width total width to center within
     * @return the text with left padding (no padding if text is wider)
     */
    public static String centerText(String text, int width) {
        int padding = (width - text.length()) / 2;
        if (padding < 0) {
            padding = 0;
        }
        return " ".repeat(padding) + text;
    }
}