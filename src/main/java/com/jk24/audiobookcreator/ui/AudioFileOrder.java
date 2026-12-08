package com.jk24.audiobookcreator.ui;

import com.jk24.audiobookcreator.model.AudioFile;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Works out the order of the audio files in a list: the order that files get
 * when they are added, and the order after some of them have been moved or
 * removed. The lists that are passed in are left unchanged.
 */
final class AudioFileOrder {

    /**
     * Compares names the way a person reads them: without regard to case, and with every run of digits as the
     * number it stands for, so that "Chapter 2" comes before "Chapter 10" and "2 Intro" before "10 Intro".
     */
    static final Comparator<String> NATURAL_ORDER = AudioFileOrder::compareNaturally;

    private AudioFileOrder() {
    }

    /**
     * Sorts audio files by file name, in natural order.
     */
    static List<AudioFile> sortedByName(Collection<AudioFile> audioFiles) {
        List<AudioFile> sorted = new ArrayList<>(audioFiles);
        sorted.sort(Comparator.comparing(AudioFile::getName, NATURAL_ORDER));
        return sorted;
    }

    private static int compareNaturally(String first, String second) {
        int i = 0;
        int j = 0;
        while (i < first.length() && j < second.length()) {
            if (Character.isDigit(first.charAt(i)) && Character.isDigit(second.charAt(j))) {
                int firstEnd = endOfDigits(first, i);
                int secondEnd = endOfDigits(second, j);
                int difference = compareNumbers(first.substring(i, firstEnd), second.substring(j, secondEnd));
                if (difference != 0) {
                    return difference;
                }
                i = firstEnd;
                j = secondEnd;
            } else {
                int difference = Character.compare(
                        Character.toLowerCase(first.charAt(i)), Character.toLowerCase(second.charAt(j)));
                if (difference != 0) {
                    return difference;
                }
                i++;
                j++;
            }
        }
        int difference = Integer.compare(first.length() - i, second.length() - j);
        // Names that only differ in case or in leading zeros still get a fixed order
        return difference != 0 ? difference : first.compareTo(second);
    }

    private static int endOfDigits(String text, int start) {
        int end = start;
        while (end < text.length() && Character.isDigit(text.charAt(end))) {
            end++;
        }
        return end;
    }

    /**
     * Compares two runs of digits as numbers of any length: without leading zeros, the longer one is the
     * larger, and two of the same length compare digit by digit.
     */
    private static int compareNumbers(String first, String second) {
        String firstDigits = first.replaceFirst("^0+(?=.)", "");
        String secondDigits = second.replaceFirst("^0+(?=.)", "");
        int difference = Integer.compare(firstDigits.length(), secondDigits.length());
        return difference != 0 ? difference : firstDigits.compareTo(secondDigits);
    }

    /**
     * Moves the items at the given positions to a gap between the items.
     * The moved items keep their order among themselves.
     *
     * @param positions the positions of the items to move
     * @param gap where they are moved to: 0 is before the first item and the
     *        size of the list is after the last one
     * @return the items in their new order
     */
    static <T> List<T> moved(List<T> items, Collection<Integer> positions, int gap) {
        Set<Integer> toMove = new HashSet<>(positions);
        List<T> moved = new ArrayList<>();
        List<T> result = new ArrayList<>();
        int insertAt = 0;
        for (int position = 0; position < items.size(); position++) {
            if (toMove.contains(position)) {
                moved.add(items.get(position));
            } else {
                result.add(items.get(position));
                if (position < gap) {
                    insertAt++;
                }
            }
        }
        result.addAll(insertAt, moved);
        return result;
    }

    /**
     * Returns the items without the ones at the given positions.
     */
    static <T> List<T> without(List<T> items, Collection<Integer> positions) {
        Set<Integer> toRemove = new HashSet<>(positions);
        List<T> result = new ArrayList<>();
        for (int position = 0; position < items.size(); position++) {
            if (!toRemove.contains(position)) {
                result.add(items.get(position));
            }
        }
        return result;
    }

    /**
     * Returns where the items at the given positions start after {@link #moved} has moved them to a gap.
     */
    static int positionAfterMove(Collection<Integer> positions, int gap) {
        return gap - (int) positions.stream().filter(position -> position < gap).count();
    }

    /**
     * Returns the gap that moves the items at the given positions one step, as a block: the gap before the
     * item ahead of the first of them, or the gap after the item behind the last of them. Items that lie
     * apart are gathered there. At the start or the end of the list the gap is the one the block already
     * lies at, which only gathers the items.
     *
     * @param positions the positions of the items to move, in ascending order and not empty
     * @param direction -1 for one step earlier, 1 for one step later
     * @param itemCount how many items the list has
     */
    static int gapOneStepAway(List<Integer> positions, int direction, int itemCount) {
        return direction < 0
                ? Math.max(0, positions.get(0) - 1)
                : Math.min(itemCount, positions.get(positions.size() - 1) + 2);
    }
}
