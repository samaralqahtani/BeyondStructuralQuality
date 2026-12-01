private int jjMoveNfa_0(int startState, int curPos) {
    int startsAt = 0;
    jjnewStateCnt = 56;
    jjstateSet[0] = startState;
    int kind = Integer.MAX_VALUE;

    while (true) {
        if (++jjround == Integer.MAX_VALUE) {
            ReInitRounds();
        }

        if (curChar < 64) {
            processLowAsciiStates(1L << curChar, kind);
        } else if (curChar < 128) {
            processHighAsciiStates(1L << (curChar & 077), kind);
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
                kind = handleState56LowAscii(l, kind);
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
    int i = jjnewStateCnt;
    while (i-- > 0) {
        switch (jjstateSet[i]) {
            case 0:
                if ((0x17fffffe07fffffeL & l) != 0L) {
                    if (kind > 28) kind = 28;
                    jjCheckNAdd(10);
                }
                if (curChar == 78) jjstateSet[jjnewStateCnt++] = 7;
                else if (curChar == 73) jjstateSet[jjnewStateCnt++] = 4;
                break;
            case 56:
                if ((0xffffffffefffffffL & l) != 0L) jjCheckNAddStates(10, 12);
                else if (curChar == 92) jjstateSet[jjnewStateCnt++] = 16;
                break;
            case 1:
                jjAddStates(27, 28);
                break;
            case 3:
                if (curChar == 73) jjstateSet[jjnewStateCnt++] = 4;
                break;
            case 4:
                if (curChar == 78) jjstateSet[jjnewStateCnt++] = 5;
                break;
            case 5:
                if (curChar == 70 && kind > 26) kind = 26;
                break;
            case 6:
                if (curChar == 78) jjstateSet[jjnewStateCnt++] = 7;
                break;
            case 7:
                if (curChar == 97) jjstateSet[jjnewStateCnt++] = 8;
                break;
            case 8:
                if (curChar == 78 && kind > 27) kind = 27;
                break;
            default:
                break;
        }
    }
}

private void processExtendedAsciiStates(int kind) {
    int i = jjnewStateCnt;
    while (i-- > 0) {
        switch (jjstateSet[i]) {
            case 56:
            case 17:
            case 16:
                if ((jjbitVec0[(curChar & 0xff) >> 6] & (1L << (curChar & 077))) != 0L) {
                    jjCheckNAddStates(10, 12);
                }
                break;
            case 1:
                if ((jjbitVec0[(curChar & 0xff) >> 6] & (1L << (curChar & 077))) != 0L) {
                    jjAddStates(27, 28);
                }
                break;
            default:
                break;
        }
    }
}

private int handleState0(long l, int kind) {
    if ((0x7000ecca00000000L & l) != 0L) {
        if (kind > 28) kind = 28;
        jjCheckNAdd(10);
    } else if ((0x3fe000000000000L & l) != 0L) {
        if (kind > 23) kind = 23;
        jjCheckNAddStates(0, 6);
    } else if (curChar == 48) {
        if (kind > 23) kind = 23;
        jjCheckNAddStates(7, 9);
    } else if (curChar == 34) {
        jjCheckNAddStates(10, 12);
    } else if (curChar == 59) {
        jjCheckNAddTwoStates(1, 2);
    } else if (curChar == 63) {
        jjstateSet[jjnewStateCnt++] = 12;
    }
    if ((0x280000000000L & l) != 0L) {
        jjAddStates(13, 21);
    } else if (curChar == 35) {
        jjAddStates(22, 24);
    }
    return kind;
}

private int handleState9And10(long l, int kind) {
    if ((0x7000ecca00000000L & l) != 0L) {
        if (kind > 28) kind = 28;
        jjCheckNAdd(10);
    }
    return kind;
}

private int handleState26And27(long l, int kind) {
    if ((0x3fe000000000000L & l) != 0L) {
        if (kind > 19) kind = 19;
        jjCheckNAdd(27);
    }
    return kind;
}

private int handleState31And32(long l, int kind) {
    if ((0x3fe000000000000L & l) != 0L) {
        if (kind > 23) kind = 23;
        jjCheckNAdd(32);
    }
    return kind;
}

private int handleState35And36(long l, int kind) {
    if ((0x3fe000000000000L & l) != 0L) {
        if (kind > 24) kind = 24;
        jjCheckNAdd(36);
    }
    return kind;
}

private int handleState56LowAscii(long l, int kind) {
    if ((0xfffffffbffffffffL & l) != 0L) {
        jjCheckNAddStates(10, 12);
    } else if (curChar == 34 && kind > 30) {
        kind = 30;
    }
    return kind;
}