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

        if (curChar < 64) {
            processCharBelow64(kind, startsAt, i);
        } else if (curChar < 128) {
            processCharBelow128(kind, startsAt, i);
        } else {
            processCharAbove127(kind, startsAt, i);
        }

        if (kind != Integer.MAX_VALUE) {
            jjmatchedKind = kind;
            jjmatchedPos = curPos;
            kind = Integer.MAX_VALUE;
        }

        ++curPos;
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

private void processCharBelow64(int kind, int startsAt, int i) {
    long l = 1L << curChar;
    do {
        switch (jjstateSet[--i]) {
            case 0:
                handleState0Below64(kind, l);
                break;
            case 56:
                handleState56Below64(kind, l);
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
            default:
                handleDefaultStateBelow64(kind, l, i);
                break;
        }
    } while (i != startsAt);
}

private void processCharBelow128(int kind, int startsAt, int i) {
    long l = 1L << (curChar & 077);
    do {
        switch (jjstateSet[--i]) {
            case 0:
                handleState0Below128(kind, l);
                break;
            case 56:
                handleState56Below128(kind, l);
                break;
            case 1:
                jjAddStates(27, 28);
                break;
            default:
                handleDefaultStateBelow128(kind, l, i);
                break;
        }
    } while (i != startsAt);
}

private void processCharAbove127(int kind, int startsAt, int i) {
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

private void handleState0Below64(int kind, long l) {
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

private void handleState56Below64(int kind, long l) {
    if ((0xfffffffbffffffffL & l) != 0L) {
        jjCheckNAddStates(10, 12);
    } else if (curChar == 34) {
        if (kind > 30) kind = 30;
    }
}

private void handleDefaultStateBelow64(int kind, long l, int i) {
    // Add other state-specific logic here as needed
}

private void handleState0Below128(int kind, long l) {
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

private void handleState56Below128(int kind, long l) {
    if ((0xffffffffefffffffL & l) != 0L) {
        jjCheckNAddStates(10, 12);
    } else if (curChar == 92) {
        jjstateSet[jjnewStateCnt++] = 16;
    }
}

private void handleDefaultStateBelow128(int kind, long l, int i) {
    // Add other state-specific logic here as needed
}