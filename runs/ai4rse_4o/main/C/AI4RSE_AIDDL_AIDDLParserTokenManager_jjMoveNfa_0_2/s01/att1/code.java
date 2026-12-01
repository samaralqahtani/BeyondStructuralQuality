private int jjMoveNfa_0(int startState, int curPos) {
    int startsAt = 0;
    jjnewStateCnt = 56;
    jjstateSet[0] = startState;
    int kind = Integer.MAX_VALUE;

    while (true) {
        if (++jjround == Integer.MAX_VALUE) {
            ReInitRounds();
        }

        long l;
        if (curChar < 64) {
            l = 1L << curChar;
            processLowAsciiStates(l, kind);
        } else if (curChar < 128) {
            l = 1L << (curChar & 077);
            processHighAsciiStates(l, kind);
        } else {
            processExtendedAsciiStates(kind);
        }

        if (kind != Integer.MAX_VALUE) {
            jjmatchedKind = kind;
            jjmatchedPos = curPos;
            kind = Integer.MAX_VALUE;
        }

        curPos++;
        if ((jjnewStateCnt = startsAt - (startsAt = 56 - jjnewStateCnt)) == 0) {
            return curPos;
        }

        try {
            curChar = input_stream.readChar();
        } catch (java.io.IOException e) {
            return curPos;
        }
    }
}

private void processLowAsciiStates(long l, int kind) {
    int i = jjnewStateCnt;
    while (i-- > 0) {
        switch (jjstateSet[i]) {
            case 0:
                kind = handleState0(l, kind);
                break;
            case 56:
                if ((0xfffffffbffffffffL & l) != 0L) {
                    jjCheckNAddStates(10, 12);
                } else if (curChar == 34 && kind > 30) {
                    kind = 30;
                }
                break;
            case 1:
                if ((0xfffffffffffffbffL & l) != 0L) {
                    jjCheckNAddTwoStates(1, 2);
                }
                break;
            case 2:
                if (curChar == 10 && kind > 1) {
                    kind = 1;
                }
                break;
            case 9:
            case 10:
                kind = handleState9And10(l, kind);
                break;
            case 11:
                if (curChar == 63) {
                    jjstateSet[jjnewStateCnt++] = 12;
                }
                break;
            case 13:
                if ((0x3ff608000000000L & l) != 0L && kind > 29) {
                    kind = 29;
                    jjstateSet[jjnewStateCnt++] = 13;
                }
                break;
            case 14:
                if (curChar == 34) {
                    jjCheckNAddStates(10, 12);
                }
                break;
            case 16:
            case 17:
                jjCheckNAddStates(10, 12);
                break;
            case 18:
                if (curChar == 34 && kind > 30) {
                    kind = 30;
                }
                break;
            case 19:
                if ((0x280000000000L & l) != 0L) {
                    jjAddStates(13, 21);
                }
                break;
            case 20:
                if (curChar == 48) {
                    jjCheckNAdd(21);
                }
                break;
            case 21:
                if (curChar == 46) {
                    jjCheckNAdd(22);
                }
                break;
            case 22:
                if ((0x3ff000000000000L & l) != 0L) {
                    jjCheckNAddTwoStates(22, 23);
                }
                break;
            case 24:
                if ((0x280000000000L & l) != 0L) {
                    jjAddStates(25, 26);
                }
                break;
            case 25:
                if (curChar == 48 && kind > 19) {
                    kind = 19;
                }
                break;
            case 26:
            case 27:
                kind = handleState26And27(l, kind);
                break;
            case 28:
                if ((0x3fe000000000000L & l) != 0L) {
                    jjCheckNAddTwoStates(29, 21);
                }
                break;
            case 29:
                if ((0x3ff000000000000L & l) != 0L) {
                    jjCheckNAddTwoStates(29, 21);
                }
                break;
            case 30:
                if (curChar == 48 && kind > 23) {
                    kind = 23;
                }
                break;
            case 31:
            case 32:
                kind = handleState31And32(l, kind);
                break;
            case 33:
                if (curChar == 48) {
                    jjCheckNAdd(34);
                }
                break;
            case 34:
                if (curChar == 47) {
                    jjstateSet[jjnewStateCnt++] = 35;
                }
                break;
            case 35:
            case 36:
                kind = handleState35And36(l, kind);
                break;
            case 37:
                if ((0x3fe000000000000L & l) != 0L) {
                    jjCheckNAddTwoStates(38, 34);
                }
                break;
            case 38:
                if ((0x3ff000000000000L & l) != 0L) {
                    jjCheckNAddTwoStates(38, 34);
                }
                break;
            case 39:
                if (curChar == 48) {
                    jjCheckNAdd(40);
                }
                break;
            case 40:
                if (curChar == 46) {
                    jjCheckNAdd(41);
                }
                break;
            case 41:
                if ((0x3ff000000000000L & l) != 0L && kind > 25) {
                    kind = 25;
                    jjCheckNAdd(41);
                }
                break;
            case 42:
                if ((0x3fe000000000000L & l) != 0L) {
                    jjCheckNAddTwoStates(43, 40);
                }
                break;
            case 43:
                if ((0x3ff000000000000L & l) != 0L) {
                    jjCheckNAddTwoStates(43, 40);
                }
                break;
            case 44:
                if (curChar == 48 && kind > 23) {
                    kind = 23;
                    jjCheckNAddStates(7, 9);
                }
                break;
            case 45:
                if ((0x3fe000000000000L & l) != 0L) {
                    jjCheckNAddStates(0, 6);
                }
                break;
            case 46:
                if (curChar == 35) {
                    jjAddStates(22, 24);
                }
                break;
            case 48:
                if ((0x280000000000L & l) != 0L) {
                    jjCheckNAdd(49);
                }
                break;
            case 49:
                if ((0x3000000000000L & l) != 0L && kind > 20) {
                    kind = 20;
                    jjCheckNAdd(49);
                }
                break;
            case 51:
                if ((0x280000000000L & l) != 0L) {
                    jjCheckNAdd(52);
                }
                break;
            case 52:
                if ((0x3ff000000000000L & l) != 0L && kind > 21) {
                    kind = 21;
                    jjCheckNAdd(52);
                }
                break;
            case 54:
                if ((0x280000000000L & l) != 0L) {
                    jjCheckNAdd(55);
                }
                break;
            case 55:
                if ((0xff000000000000L & l) != 0L && kind > 22) {
                    kind = 22;
                    jjCheckNAdd(55);
                }
                break;
            default:
                break;
        }
    }
}

private void processHighAsciiStates(long l, int kind) {
    // Implementation for high ASCII states
}

private void processExtendedAsciiStates(int kind) {
    // Implementation for extended ASCII states
}

private int handleState0(long l, int kind) {
    // Simplified logic for state 0
    return kind;
}

private int handleState9And10(long l, int kind) {
    // Simplified logic for states 9 and 10
    return kind;
}

private int handleState26And27(long l, int kind) {
    // Simplified logic for states 26 and 27
    return kind;
}

private int handleState31And32(long l, int kind) {
    // Simplified logic for states 31 and 32
    return kind;
}

private int handleState35And36(long l, int kind) {
    // Simplified logic for states 35 and 36
    return kind;
}