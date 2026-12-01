private int jjMoveNfa_0(int startState, int curPos)
{
   int startsAt = 0;
   jjnewStateCnt = 56;
   int i = 1;
   jjstateSet[0] = startState;
   int kind = 0x7fffffff;
   
   for (;;)
   {
      if (++jjround == 0x7fffffff)
         ReInitRounds();
         
      if (curChar < 64) {
          kind = processLowChars(kind);
      } else if (curChar < 128) {
          kind = processMidChars(kind);
      } else {
          kind = processHighChars(kind);
      }
      
      if (kind != 0x7fffffff)
      {
         jjmatchedKind = kind;
         jjmatchedPos = curPos;
         kind = 0x7fffffff;
      }
      
      ++curPos;
      if ((i = jjnewStateCnt) == (startsAt = 56 - (jjnewStateCnt = startsAt)))
         return curPos;
         
      try { 
          curChar = input_stream.readChar(); 
      }
      catch(java.io.IOException e) { 
          return curPos; 
      }
   }
}

private int processLowChars(int kind) {
    long l = 1L << curChar;
    int i = jjnewStateCnt;
    int startsAt = 56 - jjnewStateCnt;
    
    do {
        i--;
        switch(jjstateSet[i]) {
            case 0:
                kind = handleState0(l, kind);
                break;
            case 56:
                kind = handleState56Low(l, kind);
                break;
            case 1:
                kind = handleState1Low(l, kind);
                break;
            case 2:
                kind = handleState2(l, kind);
                break;
            case 9:
                kind = handleState9(l, kind);
                break;
            case 10:
                kind = handleState10(l, kind);
                break;
            case 11:
                handleState11();
                break;
            case 13:
                kind = handleState13(l, kind);
                break;
            case 14:
                handleState14();
                break;
            case 16:
                handleState16();
                break;
            case 17:
                handleState17Low(l, kind);
                break;
            case 18:
                kind = handleState18(kind);
                break;
            case 19:
                handleState19(l);
                break;
            case 20:
                handleState20();
                break;
            case 21:
                handleState21(l);
                break;
            case 22:
                kind = handleState22(l, kind);
                break;
            case 24:
                handleState24(l);
                break;
            case 25:
                kind = handleState25(kind);
                break;
            case 26:
                kind = handleState26(l, kind);
                break;
            case 27:
                kind = handleState27(l, kind);
                break;
            case 28:
                handleState28(l);
                break;
            case 29:
                handleState29(l);
                break;
            case 30:
                kind = handleState30(kind);
                break;
            case 31:
                kind = handleState31(l, kind);
                break;
            case 32:
                kind = handleState32(l, kind);
                break;
            case 33:
                handleState33();
                break;
            case 34:
                handleState34();
                break;
            case 35:
                kind = handleState35(l, kind);
                break;
            case 36:
                kind = handleState36(l, kind);
                break;
            case 37:
                handleState37(l);
                break;
            case 38:
                handleState38(l);
                break;
            case 39:
                handleState39();
                break;
            case 40:
                handleState40();
                break;
            case 41:
                kind = handleState41(l, kind);
                break;
            case 42:
                handleState42(l);
                break;
            case 43:
                handleState43(l);
                break;
            case 44:
                kind = handleState44(kind);
                break;
            case 45:
                kind = handleState45(l, kind);
                break;
            case 46:
                handleState46();
                break;
            case 48:
                handleState48(l);
                break;
            case 49:
                kind = handleState49(l, kind);
                break;
            case 51:
                handleState51(l);
                break;
            case 52:
                kind = handleState52(l, kind);
                break;
            case 54:
                handleState54(l);
                break;
            case 55:
                kind = handleState55(l, kind);
                break;
        }
    } while(i != startsAt);
    
    return kind;
}

private int processMidChars(int kind) {
    long l = 1L << (curChar & 077);
    int i = jjnewStateCnt;
    int startsAt = 56 - jjnewStateCnt;
    
    do {
        i--;
        switch(jjstateSet[i]) {
            case 0:
                kind = handleMidState0(l, kind);
                break;
            case 56:
                handleMidState56(l);
                break;
            case 1:
                handleMidState1();
                break;
            case 3:
                handleMidState3();
                break;
            case 4:
                handleMidState4();
                break;
            case 5:
                kind = handleMidState5(kind);
                break;
            case 6:
                handleMidState6();
                break;
            case 7:
                handleMidState7();
                break;
            case 8:
                kind = handleMidState8(kind);
                break;
            case 9:
                kind = handleMidState9(l, kind);
                break;
            case 10:
                kind = handleMidState10(l, kind);
                break;
            case 12:
                kind = handleMidState12(l, kind);
                break;
            case 13:
                kind = handleMidState13(l, kind);
                break;
            case 15:
                handleMidState15();
                break;
            case 16:
                handleMidState16();
                break;
            case 17:
                handleMidState17(l);
                break;
            case 23:
                handleMidState23(l);
                break;
            case 47:
                handleMidState47();
                break;
            case 50:
                handleMidState50();
                break;
            case 52:
                kind = handleMidState52(l, kind);
                break;
            case 53:
                handleMidState53();
                break;
        }
    } while(i != startsAt);
    
    return kind;
}

private int processHighChars(int kind) {
    int i2 = (curChar & 0xff) >> 6;
    long l2 = 1L << (curChar & 077);
    int i = jjnewStateCnt;
    int startsAt = 56 - jjnewStateCnt;
    
    do {
        i--;
        switch(jjstateSet[i]) {
            case 56:
            case 17:
            case 16:
                handleHighStates(i2, l2);
                break;
            case 1:
                handleHighState1(i2, l2);
                break;
        }
    } while(i != startsAt);
    
    return kind;
}

// Individual state handlers for low characters
private int handleState0(long l, int kind) {
    if ((0x7000ecca00000000L & l) != 0L) {
        if (kind > 28)
            kind = 28;
        jjCheckNAdd(10);
    }
    else if ((0x3fe000000000000L & l) != 0L) {
        if (kind > 23)
            kind = 23;
        jjCheckNAddStates(0, 6);
    }
    else if (curChar == 48) {
        if (kind > 23)
            kind = 23;
        jjCheckNAddStates(7, 9);
    }
    else if (curChar == 34)
        jjCheckNAddStates(10, 12);
    else if (curChar == 59)
        jjCheckNAddTwoStates(1, 2);
    else if (curChar == 63)
        jjstateSet[jjnewStateCnt++] = 12;
    if ((0x280000000000L & l) != 0L)
        jjAddStates(13, 21);
    else if (curChar == 35)
        jjAddStates(22, 24);
    return kind;
}

private int handleState56Low(long l, int kind) {
    if ((0xfffffffbffffffffL & l) != 0L)
        jjCheckNAddStates(10, 12);
    else if (curChar == 34) {
        if (kind > 30)
            kind = 30;
    }
    return kind;
}

private int handleState1Low(long l, int kind) {
    if ((0xfffffffffffffbffL & l) != 0L)
        jjCheckNAddTwoStates(1, 2);
    return kind;
}

private int handleState2(long l, int kind) {
    if (curChar == 10 && kind > 1)
        kind = 1;
    return kind;
}

private int handleState9(long l, int kind) {
    if ((0x7000ecca00000000L & l) == 0L)
        return kind;
    if (kind > 28)
        kind = 28;
    jjCheckNAdd(10);
    return kind;
}

private int handleState10(long l, int kind) {
    if ((0x73ff6cca00000000L & l) == 0L)
        return kind;
    if (kind > 28)
        kind = 28;
    jjCheckNAdd(10);
    return kind;
}

private void handleState11() {
    if (curChar == 63)
        jjstateSet[jjnewStateCnt++] = 12;
}

private int handleState13(long l, int kind) {
    if ((0x3ff608000000000L & l) == 0L)
        return kind;
    if (kind > 29)
        kind = 29;
    jjstateSet[jjnewStateCnt++] = 13;
    return kind;
}

private void handleState14() {
    if (curChar == 34)
        jjCheckNAddStates(10, 12);
}

private void handleState16() {
    jjCheckNAddStates(10, 12);
}

private void handleState17Low(long l, int kind) {
    if ((0xfffffffbffffffffL & l) != 0L)
        jjCheckNAddStates(10, 12);
}

private int handleState18(int kind) {
    if (curChar == 34 && kind > 30)
        kind = 30;
    return kind;
}

private void handleState19(long l) {
    if ((0x280000000000L & l) != 0L)
        jjAddStates(13, 21);
}

private void handleState20() {
    if (curChar == 48)
        jjCheckNAdd(21);
}

private void handleState21(long l) {
    if (curChar == 46)
        jjCheckNAdd(22);
}

private int handleState22(long l, int kind) {
    if ((0x3ff000000000000L & l) != 0L)
        jjCheckNAddTwoStates(22, 23);
    return kind;
}

private void handleState24(long l) {
    if ((0x280000000000L & l) != 0L)
        jjAddStates(25, 26);
}

private int handleState25(int kind) {
    if (curChar == 48 && kind > 19)
        kind = 19;
    return kind;
}

private int handleState26(long l, int kind) {
    if ((0x3fe000000000000L & l) == 0L)
        return kind;
    if (kind > 19)
        kind = 19;
    jjCheckNAdd(27);
    return kind;
}

private int handleState27(long l, int kind) {
    if ((0x3ff000000000000L & l) == 0L)
        return kind;
    if (kind > 19)
        kind = 19;
    jjCheckNAdd(27);
    return kind;
}

private void handleState28(long l) {
    if ((0x3fe000000000000L & l) != 0L)
        jjCheckNAddTwoStates(29, 21);
}

private void handleState29(long l) {
    if ((0x3ff000000000000L & l) != 0L)
        jjCheckNAddTwoStates(29, 21);
}

private int handleState30(int kind) {
    if (curChar == 48 && kind > 23)
        kind = 23;
    return kind;
}

private int handleState31(long l, int kind) {
    if ((0x3fe000000000000L & l) == 0L)
        return kind;
    if (kind > 23)
        kind = 23;
    jjCheckNAdd(32);
    return kind;
}

private int handleState32(long l, int kind) {
    if ((0x3ff000000000000L & l) == 0L)
        return kind;
    if (kind > 23)
        kind = 23;
    jjCheckNAdd(32);
    return kind;
}

private void handleState33() {
    if (curChar == 48)
        jjCheckNAdd(34);
}

private void handleState34() {
    if (curChar == 47)
        jjstateSet[jjnewStateCnt++] = 35;
}

private int handleState35(long l, int kind) {
    if ((0x3fe000000000000L & l) == 0L)
        return kind;
    if (kind > 24)
        kind = 24;
    jjCheckNAdd(36);
    return kind;
}

private int handleState36(long l, int kind) {
    if ((0x3ff000000000000L & l) == 0L)
        return kind;
    if (kind > 24)
        kind = 24;
    jjCheckNAdd(36);
    return kind;
}

private void handleState37(long l) {
    if ((0x3fe000000000000L & l) != 0L)
        jjCheckNAddTwoStates(38, 34);
}

private void handleState38(long l) {
    if ((0x3ff000000000000L & l) != 0L)
        jjCheckNAddTwoStates(38, 34);
}

private void handleState39() {
    if (curChar == 48)
        jjCheckNAdd(40);
}

private void handleState40() {
    if (curChar == 46)
        jjCheckNAdd(41);
}

private int handleState41(long l, int kind) {
    if ((0x3ff000000000000L & l) == 0L)
        return kind;
    if (kind > 25)
        kind = 25;
    jjCheckNAdd(41);
    return kind;
}

private void handleState42(long l) {
    if ((0x3fe000000000000L & l) != 0L)
        jjCheckNAddTwoStates(43, 40);
}

private void handleState43(long l) {
    if ((0x3ff000000000000L & l) != 0L)
        jjCheckNAddTwoStates(43, 40);
}

private int handleState44(int kind) {
    if (curChar != 48)
        return kind;
    if (kind > 23)
        kind = 23;
    jjCheckNAddStates(7, 9);
    return kind;
}

private int handleState45(long l, int kind) {
    if ((0x3fe000000000000L & l) == 0L)
        return kind;
    if (kind > 23)
        kind = 23;
    jjCheckNAddStates(0, 6);
    return kind;
}

private void handleState46() {
    if (curChar == 35)
        jjAddStates(22, 24);
}

private void handleState48(long l) {
    if ((0x280000000000L & l) != 0L)
        jjCheckNAdd(49);
}

private int handleState49(long l, int kind) {
    if ((0x3000000000000L & l) == 0L)
        return kind;
    if (kind > 20)
        kind = 20;
    jjCheckNAdd(49);
    return kind;
}

private void handleState51(long l) {
    if ((0x280000000000L & l) != 0L)
        jjCheckNAdd(52);
}

private int handleState52(long l, int kind) {
    if ((0x3ff000000000000L & l) == 0L)
        return kind;
    if (kind > 21)
        kind = 21;
    jjCheckNAdd(52);
    return kind;
}

private void handleState54(long l) {
    if ((0x280000000000L & l) != 0L)
        jjCheckNAdd(55);
}

private int handleState55(long l, int kind) {
    if ((0xff000000000000L & l) == 0L)
        return kind;
    if (kind > 22)
        kind = 22;
    jjCheckNAdd(55);
    return kind;
}

// Mid character handlers
private int handleMidState0(long l, int kind) {
    if ((0x17fffffe07fffffeL & l) != 0L) {
        if (kind > 28)
            kind = 28;
        jjCheckNAdd(10);
    }
    if (curChar == 78)
        jjstateSet[jjnewStateCnt++] = 7;
    else if (curChar == 73)
        jjstateSet[jjnewStateCnt++] = 4;
    return kind;
}

private void handleMidState56(long l) {
    if ((0xffffffffefffffffL & l) != 0L)
        jjCheckNAddStates(10, 12);
    else if (curChar == 92)
        jjstateSet[jjnewStateCnt++] = 16;
}

private void handleMidState1() {
    jjAddStates(27, 28);
}

private void handleMidState3() {
    if (curChar == 73)
        jjstateSet[jjnewStateCnt++] = 4;
}

private void handleMidState4() {
    if (curChar == 78)
        jjstateSet[jjnewStateCnt++] = 5;
}

private int handleMidState5(int kind) {
    if (curChar == 70 && kind > 26)
        kind = 26;
    return kind;
}

private void handleMidState6() {
    if (curChar == 78)
        jjstateSet[jjnewStateCnt++] = 7;
}

private void handleMidState7() {
    if (curChar == 97)
        jjstateSet[jjnewStateCnt++] = 8;
}

private int handleMidState8(int kind) {
    if (curChar == 78 && kind > 27)
        kind = 27;
    return kind;
}

private int handleMidState9(long l, int kind) {
    if ((0x17fffffe07fffffeL & l) == 0L)
        return kind;
    if (kind > 28)
        kind = 28;
    jjCheckNAdd(10);
    return kind;
}

private int handleMidState10(long l, int kind) {
    if ((0x17fffffe87fffffeL & l) == 0L)
        return kind;
    if (kind > 28)
        kind = 28;
    jjCheckNAdd(10);
    return kind;
}

private int handleMidState12(long l, int kind) {
    if ((0x7fffffe07fffffeL & l) == 0L)
        return kind;
    if (kind > 29)
        kind = 29;
    jjCheckNAdd(13);
    return kind;
}

private int handleMidState13(long l, int kind) {
    if ((0x7fffffe87fffffeL & l) == 0L)
        return kind;
    if (kind > 29)
        kind = 29;
    jjCheckNAdd(13);
    return kind;
}

private void handleMidState15() {
    if (curChar == 92)
        jjstateSet[jjnewStateCnt++] = 16;
}

private void handleMidState16() {
    jjCheckNAddStates(10, 12);
}

private void handleMidState17(long l) {
    if ((0xffffffffefffffffL & l) != 0L)
        jjCheckNAddStates(10, 12);
}

private void handleMidState23(long l) {
    if ((0x2000000020L & l) != 0L)
        jjAddStates(29, 31);
}

private void handleMidState47() {
    if (curChar == 98)
        jjAddStates(32, 33);
}

private void handleMidState50() {
    if (curChar == 120)
        jjCheckNAddTwoStates(51, 52);
}

private int handleMidState52(long l, int kind) {
    if ((0x7e0000007eL & l) == 0L)
        return kind;
    if (kind > 21)
        kind = 21;
    jjCheckNAdd(52);
    return kind;
}

private void handleMidState53() {
    if (curChar == 111)
        jjAddStates(34, 35);
}

// High character handlers
private void handleHighStates(int i2, long l2) {
    if ((jjbitVec0[i2] & l2) != 0L)
        jjCheckNAddStates(10, 12);
}

private void handleHighState1(int i2, long l2) {
    if ((jjbitVec0[i2] & l2) != 0L)
        jjAddStates(27, 28);
}