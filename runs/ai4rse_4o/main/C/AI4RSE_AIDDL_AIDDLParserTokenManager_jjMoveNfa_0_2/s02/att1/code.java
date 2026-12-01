private int jjMoveNfa_0(int startState, int curPos) {
    int startsAt = 0;
    jjnewStateCnt = 56;
    int i = 1;
    jjstateSet[0] = startState;
    int kind = Integer.MAX_VALUE;

    while (true) {
        if (++jjround == Integer.MAX_VALUE) {
            ReInitRounds();
        }

        long l;
        if (curChar < 64) {
            l = 1L << curChar;
            processStatesForCharBelow64(l, kind, startsAt, i);
        } else if (curChar < 128) {
            l = 1L << (curChar & 077);
            processStatesForCharBelow128(l, kind, startsAt, i);
        } else {
            processStatesForCharAbove128(startsAt, i);
        }

        if (kind != Integer.MAX_VALUE) {
            jjmatchedKind = kind;
            jjmatchedPos = curPos;
            kind = Integer.MAX_VALUE;
        }

        curPos++;
        if ((i = jjnewStateCnt) == (startsAt = 56 - (jjnewStateCnt = startsAt))) {
            return curPos;
        }

        try {
            curChar = input_stream.readChar();
        } catch (java.io.IOException e) {
            return curPos;
        }
    }
}

private void processStatesForCharBelow64(long l, int kind, int startsAt, int i) {
    do {
        switch (jjstateSet[--i]) {
            case 0:
                handleState0ForCharBelow64(l, kind);
                break;
            case 56:
                handleState56ForCharBelow64(l, kind);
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
                handleState9And10ForCharBelow64(l, kind);
                break;
            case 11:
                if (curChar == 63) {
                    jjstateSet[jjnewStateCnt++] = 12;
                }
                break;
            case 13:
                if ((0x3ff608000000000L & l) != 0L) {
                    if (kind > 29) kind = 29;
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
                if ((0xfffffffbffffffffL & l) != 0L) {
                    jjCheckNAddStates(10, 12);
                }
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
            default:
                break;
        }
    } while (i != startsAt);
}

private void processStatesForCharBelow128(long l, int kind, int startsAt, int i) {
    do {
        switch (jjstateSet[--i]) {
            case 0:
                handleState0ForCharBelow128(l, kind);
                break;
            case 56:
                handleState56ForCharBelow128(l, kind);
                break;
            case 1:
                jjAddStates(27, 28);
                break;
            case 3:
                if (curChar == 73) {
                    jjstateSet[jjnewStateCnt++] = 4;
                }
                break;
            case 4:
                if (curChar == 78) {
                    jjstateSet[jjnewStateCnt++] = 5;
                }
                break;
            case 5:
                if (curChar == 70 && kind > 26) {
                    kind = 26;
                }
                break;
            case 6:
                if (curChar == 78) {
                    jjstateSet[jjnewStateCnt++] = 7;
                }
                break;
            case 7:
                if (curChar == 97) {
                    jjstateSet[jjnewStateCnt++] = 8;
                }
                break;
            case 8:
                if (curChar == 78 && kind > 27) {
                    kind = 27;
                }
                break;
            case 9:
            case 10:
                handleState9And10ForCharBelow128(l, kind);
                break;
            case 12:
            case 13:
                handleState12And13ForCharBelow128(l, kind);
                break;
            case 15:
                if (curChar == 92) {
                    jjstateSet[jjnewStateCnt++] = 16;
                }
                break;
            case 16:
            case 17:
                if ((0xffffffffefffffffL & l) != 0L) {
                    jjCheckNAddStates(10, 12);
                }
                break;
            default:
                break;
        }
    } while (i != startsAt);
}

private void processStatesForCharAbove128(int startsAt, int i) {
    int i2 = (curChar & 0xff) >> 6;
    long l2 = 1L << (curChar & 077);
    do {
        switch (jjstateSet[--i]) {
            case 56:
            case 17:
            case 16:
                if ((jjbitVec0[i2] & l2) != 0L) {
                    jjCheckNAddStates(10, 12);
                }
                break;
            case 1:
                if ((jjbitVec0[i2] & l2) != 0L) {
                    jjAddStates(27, 28);
                }
                break;
            default:
                break;
        }
    } while (i != startsAt);
}

private void handleState0ForCharBelow64(long l, int kind) {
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
}

private void handleState56ForCharBelow64(long l, int kind) {
    if ((0xfffffffbffffffffL & l) != 0L) {
        jjCheckNAddStates(10, 12);
    } else if (curChar == 34) {
        if (kind > 30) kind = 30;
    }
}

private void handleState9And10ForCharBelow64(long l, int kind) {
    if ((0x7000ecca00000000L & l) != 0L) {
        if (kind > 28) kind = 28;
        jjCheckNAdd(10);
    }
}

private void handleState0ForCharBelow128(long l, int kind) {
    if ((0x17fffffe07fffffeL & l) != 0L) {
        if (kind > 28) kind = 28;
        jjCheckNAdd(10);
    }
    if (curChar == 78) {
        jjstateSet[jjnewStateCnt++] = 7;
    } else if (curChar == 73) {
        jjstateSet[jjnewStateCnt++] = 4;
    }
}

private void handleState56ForCharBelow128(long l, int kind) {
    if ((0xffffffffefffffffL & l) != 0L) {
        jjCheckNAddStates(10, 12);
    } else if (curChar == 92) {
        jjstateSet[jjnewStateCnt++] = 16;
    }
}

private void handleState9And10ForCharBelow128(long l, int kind) {
    if ((0x17fffffe07fffffeL & l) != 0L) {
        if (kind > 28) kind = 28;
        jjCheckNAdd(10);
    }
}

private void handleState12And13ForCharBelow128(long l, int kind) {
    if ((0x7fffffe07fffffeL & l) != 0L) {
        if (kind > 29) kind = 29;
        jjCheckNAdd(13);
    }
}