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
            processCharLessThan64(kind, startsAt, i);
        } else if (curChar < 128) {
            processCharLessThan128(kind, startsAt, i);
        } else {
            processCharGreaterThan127(kind, startsAt, i);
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

private void processCharLessThan64(int kind, int startsAt, int i) {
    long l = 1L << curChar;
    do {
        switch (jjstateSet[--i]) {
            case 0:
                handleState0ForCharLessThan64(kind, l);
                break;
            case 56:
                handleState56ForCharLessThan64(kind, l);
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
                handleState9And10ForCharLessThan64(kind, l);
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
                handleState16And17ForCharLessThan64(kind, l);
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
                handleState26And27ForCharLessThan64(kind, l);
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
                handleState31And32ForCharLessThan64(kind, l);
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
                handleState35And36ForCharLessThan64(kind, l);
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
    } while (i != startsAt);
}

private void processCharLessThan128(int kind, int startsAt, int i) {
    long l = 1L << (curChar & 077);
    do {
        switch (jjstateSet[--i]) {
            case 0:
                handleState0ForCharLessThan128(kind, l);
                break;
            case 56:
                handleState56ForCharLessThan128(kind, l);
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
                handleState9And10ForCharLessThan128(kind, l);
                break;
            case 12:
            case 13:
                handleState12And13ForCharLessThan128(kind, l);
                break;
            case 15:
                if (curChar == 92) {
                    jjstateSet[jjnewStateCnt++] = 16;
                }
                break;
            case 16:
            case 17:
                handleState16And17ForCharLessThan128(kind, l);
                break;
            case 23:
                if ((0x2000000020L & l) != 0L) {
                    jjAddStates(29, 31);
                }
                break;
            case 47:
                if (curChar == 98) {
                    jjAddStates(32, 33);
                }
                break;
            case 50:
                if (curChar == 120) {
                    jjCheckNAddTwoStates(51, 52);
                }
                break;
            case 52:
                if ((0x7e0000007eL & l) != 0L && kind > 21) {
                    kind = 21;
                    jjCheckNAdd(52);
                }
                break;
            case 53:
                if (curChar == 111) {
                    jjAddStates(34, 35);
                }
                break;
            default:
                break;
        }
    } while (i != startsAt);
}

private void processCharGreaterThan127(int kind, int startsAt, int i) {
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

private void handleState0ForCharLessThan64(int kind, long l) {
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

private void handleState56ForCharLessThan64(int kind, long l) {
    if ((0xfffffffbffffffffL & l) != 0L) {
        jjCheckNAddStates(10, 12);
    } else if (curChar == 34) {
        if (kind > 30) kind = 30;
    }
}

private void handleState9And10ForCharLessThan64(int kind, long l) {
    if ((0x7000ecca00000000L & l) != 0L) {
        if (kind > 28) kind = 28;
        jjCheckNAdd(10);
    }
}

private void handleState16And17ForCharLessThan64(int kind, long l) {
    if ((0xfffffffbffffffffL & l) != 0L) {
        jjCheckNAddStates(10, 12);
    }
}

private void handleState26And27ForCharLessThan64(int kind, long l) {
    if ((0x3fe000000000000L & l) != 0L) {
        if (kind > 19) kind = 19;
        jjCheckNAdd(27);
    }
}

private void handleState31And32ForCharLessThan64(int kind, long l) {
    if ((0x3fe000000000000L & l) != 0L) {
        if (kind > 23) kind = 23;
        jjCheckNAdd(32);
    }
}

private void handleState35And36ForCharLessThan64(int kind, long l) {
    if ((0x3fe000000000000L & l) != 0L) {
        if (kind > 24) kind = 24;
        jjCheckNAdd(36);
    }
}

private void handleState0ForCharLessThan128(int kind, long l) {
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

private void handleState56ForCharLessThan128(int kind, long l) {
    if ((0xffffffffefffffffL & l) != 0L) {
        jjCheckNAddStates(10, 12);
    } else if (curChar == 92) {
        jjstateSet[jjnewStateCnt++] = 16;
    }
}

private void handleState9And10ForCharLessThan128(int kind, long l) {
    if ((0x17fffffe07fffffeL & l) != 0L) {
        if (kind > 28) kind = 28;
        jjCheckNAdd(10);
    }
}

private void handleState12And13ForCharLessThan128(int kind, long l) {
    if ((0x7fffffe07fffffeL & l) != 0L) {
        if (kind > 29) kind = 29;
        jjCheckNAdd(13);
    }
}

private void handleState16And17ForCharLessThan128(int kind, long l) {
    if ((0xffffffffefffffffL & l) != 0L) {
        jjCheckNAddStates(10, 12);
    }
}