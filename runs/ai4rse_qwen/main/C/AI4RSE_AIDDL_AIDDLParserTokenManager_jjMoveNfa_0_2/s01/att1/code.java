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
      if (curChar < 64)
      {
         kind = processCurCharLessThan64(kind, startsAt, i);
         i = jjnewStateCnt;
      }
      else if (curChar < 128)
      {
         kind = processCurCharLessThan128(kind, startsAt, i);
         i = jjnewStateCnt;
      }
      else
      {
         kind = processCurCharGreaterEqual128(kind, startsAt, i);
         i = jjnewStateCnt;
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
      try { curChar = input_stream.readChar(); }
      catch(java.io.IOException e) { return curPos; }
   }
}

private int processCurCharLessThan64(int kind, int startsAt, int i) {
    long l = 1L << curChar;
    int currentStateIndex = i;
    do
    {
        i = processStateForCharLessThan64(--currentStateIndex, l, kind);
    } while(currentStateIndex != startsAt);
    return kind;
}

private int processCurCharLessThan128(int kind, int startsAt, int i) {
    long l = 1L << (curChar & 077);
    int currentStateIndex = i;
    do
    {
        i = processStateForCharLessThan128(--currentStateIndex, l, kind);
    } while(currentStateIndex != startsAt);
    return kind;
}

private int processCurCharGreaterEqual128(int kind, int startsAt, int i) {
    int i2 = (curChar & 0xff) >> 6;
    long l2 = 1L << (curChar & 077);
    int currentStateIndex = i;
    do
    {
        i = processStateForCharGreaterEqual128(--currentStateIndex, i2, l2);
    } while(currentStateIndex != startsAt);
    return kind;
}

private int processStateForCharLessThan64(int stateIndex, long l, int kind) {
    switch(jjstateSet[stateIndex])
    {
       case 0:
          return handleState0(l, kind);
       case 56:
          return handleState56(l, kind);
       case 1:
          return handleState1(l, kind);
       case 2:
          return handleState2(kind);
       case 9:
          return handleState9(l, kind);
       case 10:
          return handleState10(l, kind);
       case 11:
          return handleState11();
       case 13:
          return handleState13(l, kind);
       case 14:
          return handleState14();
       case 16:
          return handleState16();
       case 17:
          return handleState17(l, kind);
       case 18:
          return handleState18(kind);
       case 19:
          return handleState19(l);
       case 20:
          return handleState20();
       case 21:
          return handleState21();
       case 22:
          return handleState22(l, kind);
       case 24:
          return handleState24(l);
       case 25:
          return handleState25(kind);
       case 26:
          return handleState26(l, kind);
       case 27:
          return handleState27(l, kind);
       case 28:
          return handleState28(l);
       case 29:
          return handleState29(l);
       case 30:
          return handleState30(kind);
       case 31:
          return handleState31(l, kind);
       case 32:
          return handleState32(l, kind);
       case 33:
          return handleState33();
       case 34:
          return handleState34();
       case 35:
          return handleState35(l, kind);
       case 36:
          return handleState36(l, kind);
       case 37:
          return handleState37(l);
       case 38:
          return handleState38(l);
       case 39:
          return handleState39();
       case 40:
          return handleState40();
       case 41:
          return handleState41(l, kind);
       case 42:
          return handleState42(l);
       case 43:
          return handleState43(l);
       case 44:
          return handleState44(kind);
       case 45:
          return handleState45(l, kind);
       case 46:
          return handleState46();
       case 48:
          return handleState48(l);
       case 49:
          return handleState49(l, kind);
       case 51:
          return handleState51(l);
       case 52:
          return handleState52(l, kind);
       case 54:
          return handleState54(l);
       case 55:
          return handleState55(l, kind);
       default : return jjnewStateCnt;
    }
}

private int processStateForCharLessThan128(int stateIndex, long l, int kind) {
    switch(jjstateSet[stateIndex])
    {
       case 0:
          return handleState0Char7F(l, kind);
       case 56:
          return handleState56Char7F(l, kind);
       case 1:
          return handleState1Char7F();
       case 3:
          return handleState3Char7F();
       case 4:
          return handleState4Char7F();
       case 5:
          return handleState5Char7F(kind);
       case 6:
          return handleState6Char7F();
       case 7:
          return handleState7Char7F();
       case 8:
          return handleState8Char7F(kind);
       case 9:
          return handleState9Char7F(l, kind);
       case 10:
          return handleState10Char7F(l, kind);
       case 12:
          return handleState12Char7F(l, kind);
       case 13:
          return handleState13Char7F(l, kind);
       case 15:
          return handleState15Char7F();
       case 16:
          return handleState16Char7F();
       case 17:
          return handleState17Char7F(l, kind);
       case 23:
          return handleState23Char7F(l);
       case 47:
          return handleState47Char7F();
       case 50:
          return handleState50Char7F();
       case 52:
          return handleState52Char7F(l, kind);
       case 53:
          return handleState53Char7F();
       default : return jjnewStateCnt;
    }
}

private int processStateForCharGreaterEqual128(int stateIndex, int i2, long l2) {
    switch(jjstateSet[stateIndex])
    {
       case 56:
       case 17:
       case 16:
          return handleHighCharStates(i2, l2);
       case 1:
          return handleHighCharState1(i2, l2);
       default : return jjnewStateCnt;
    }
}

// Individual state handlers
private int handleState0(long l, int kind) {
    if ((0x7000ecca00000000L & l) != 0L)
    {
       if (kind > 28)
          kind = 28;
       jjCheckNAdd(10);
    }
    else if ((0x3fe000000000000L & l) != 0L)
    {
       if (kind > 23)
          kind = 23;
       jjCheckNAddStates(0, 6);
    }
    else if (curChar == 48)
    {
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

private int handleState56(long l, int kind) {
    if ((0xfffffffbffffffffL & l) != 0L)
       jjCheckNAddStates(10, 12);
    else if (curChar == 34)
    {
       if (kind > 30)
          kind = 30;
    }
    return kind;
}

private int handleState1(long l, int kind) {
    if ((0xfffffffffffffbffL & l) != 0L)
       jjCheckNAddTwoStates(1, 2);
    return kind;
}

private int handleState2(int kind) {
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

private int handleState11() {
    if (curChar == 63)
       jjstateSet[jjnewStateCnt++] = 12;
    return jjnewStateCnt;
}

private int handleState13(long l, int kind) {
    if ((0x3ff608000000000L & l) == 0L)
       return kind;
    if (kind > 29)
       kind = 29;
    jjstateSet[jjnewStateCnt++] = 13;
    return kind;
}

private int handleState14() {
    if (curChar == 34)
       jjCheckNAddStates(10, 12);
    return jjnewStateCnt;
}

private int handleState16() {
    jjCheckNAddStates(10, 12);
    return jjnewStateCnt;
}

private int handleState17(long l, int kind) {
    if ((0xfffffffbffffffffL & l) != 0L)
       jjCheckNAddStates(10, 12);
    return kind;
}

private int handleState18(int kind) {
    if (curChar == 34 && kind > 30)
       kind = 30;
    return kind;
}

private int handleState19(long l) {
    if ((0x280000000000L & l) != 0L)
       jjAddStates(13, 21);
    return jjnewStateCnt;
}

private int handleState20() {
    if (curChar == 48)
       jjCheckNAdd(21);
    return jjnewStateCnt;
}

private int handleState21() {
    if (curChar == 46)
       jjCheckNAdd(22);
    return jjnewStateCnt;
}

private int handleState22(long l, int kind) {
    if ((0x3ff000000000000L & l) != 0L)
       jjCheckNAddTwoStates(22, 23);
    return jjnewStateCnt;
}

private int handleState24(long l) {
    if ((0x280000000000L & l) != 0L)
       jjAddStates(25, 26);
    return jjnewStateCnt;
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

private int handleState28(long l) {
    if ((0x3fe000000000000L & l) != 0L)
       jjCheckNAddTwoStates(29, 21);
    return jjnewStateCnt;
}

private int handleState29(long l) {
    if ((0x3ff000000000000L & l) != 0L)
       jjCheckNAddTwoStates(29, 21);
    return jjnewStateCnt;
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

private int handleState33() {
    if (curChar == 48)
       jjCheckNAdd(34);
    return jjnewStateCnt;
}

private int handleState34() {
    if (curChar == 47)
       jjstateSet[jjnewStateCnt++] = 35;
    return jjnewStateCnt;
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

private int handleState37(long l) {
    if ((0x3fe000000000000L & l) != 0L)
       jjCheckNAddTwoStates(38, 34);
    return jjnewStateCnt;
}

private int handleState38(long l) {
    if ((0x3ff000000000000L & l) != 0L)
       jjCheckNAddTwoStates(38, 34);
    return jjnewStateCnt;
}

private int handleState39() {
    if (curChar == 48)
       jjCheckNAdd(40);
    return jjnewStateCnt;
}

private int handleState40() {
    if (curChar == 46)
       jjCheckNAdd(41);
    return jjnewStateCnt;
}

private int handleState41(long l, int kind) {
    if ((0x3ff000000000000L & l) == 0L)
       return kind;
    if (kind > 25)
       kind = 25;
    jjCheckNAdd(41);
    return kind;
}

private int handleState42(long l) {
    if ((0x3fe000000000000L & l) != 0L)
       jjCheckNAddTwoStates(43, 40);
    return jjnewStateCnt;
}

private int handleState43(long l) {
    if ((0x3ff000000000000L & l) != 0L)
       jjCheckNAddTwoStates(43, 40);
    return jjnewStateCnt;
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

private int handleState46() {
    if (curChar == 35)
       jjAddStates(22, 24);
    return jjnewStateCnt;
}

private int handleState48(long l) {
    if ((0x280000000000L & l) != 0L)
       jjCheckNAdd(49);
    return jjnewStateCnt;
}

private int handleState49(long l, int kind) {
    if ((0x3000000000000L & l) == 0L)
       return kind;
    if (kind > 20)
       kind = 20;
    jjCheckNAdd(49);
    return kind;
}

private int handleState51(long l) {
    if ((0x280000000000L & l) != 0L)
       jjCheckNAdd(52);
    return jjnewStateCnt;
}

private int handleState52(long l, int kind) {
    if ((0x3ff000000000000L & l) == 0L)
       return kind;
    if (kind > 21)
       kind = 21;
    jjCheckNAdd(52);
    return kind;
}

private int handleState54(long l) {
    if ((0x280000000000L & l) != 0L)
       jjCheckNAdd(55);
    return jjnewStateCnt;
}

private int handleState55(long l, int kind) {
    if ((0xff000000000000L & l) == 0L)
       return kind;
    if (kind > 22)
       kind = 22;
    jjCheckNAdd(55);
    return kind;
}

// Char 7F handlers
private int handleState0Char7F(long l, int kind) {
    if ((0x17fffffe07fffffeL & l) != 0L)
    {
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

private int handleState56Char7F(long l, int kind) {
    if ((0xffffffffefffffffL & l) != 0L)
       jjCheckNAddStates(10, 12);
    else if (curChar == 92)
       jjstateSet[jjnewStateCnt++] = 16;
    return kind;
}

private int handleState1Char7F() {
    jjAddStates(27, 28);
    return jjnewStateCnt;
}

private int handleState3Char7F() {
    if (curChar == 73)
       jjstateSet[jjnewStateCnt++] = 4;
    return jjnewStateCnt;
}

private int handleState4Char7F() {
    if (curChar == 78)
       jjstateSet[jjnewStateCnt++] = 5;
    return jjnewStateCnt;
}

private int handleState5Char7F(int kind) {
    if (curChar == 70 && kind > 26)
       kind = 26;
    return kind;
}

private int handleState6Char7F() {
    if (curChar == 78)
       jjstateSet[jjnewStateCnt++] = 7;
    return jjnewStateCnt;
}

private int handleState7Char7F() {
    if (curChar == 97)
       jjstateSet[jjnewStateCnt++] = 8;
    return jjnewStateCnt;
}

private int handleState8Char7F(int kind) {
    if (curChar == 78 && kind > 27)
       kind = 27;
    return kind;
}

private int handleState9Char7F(long l, int kind) {
    if ((0x17fffffe07fffffeL & l) == 0L)
       return kind;
    if (kind > 28)
       kind = 28;
    jjCheckNAdd(10);
    return kind;
}

private int handleState10Char7F(long l, int kind) {
    if ((0x17fffffe87fffffeL & l) == 0L)
       return kind;
    if (kind > 28)
       kind = 28;
    jjCheckNAdd(10);
    return kind;
}

private int handleState12Char7F(long l, int kind) {
    if ((0x7fffffe07fffffeL & l) == 0L)
       return kind;
    if (kind > 29)
       kind = 29;
    jjCheckNAdd(13);
    return kind;
}

private int handleState13Char7F(long l, int kind) {
    if ((0x7fffffe87fffffeL & l) == 0L)
       return kind;
    if (kind > 29)
       kind = 29;
    jjCheckNAdd(13);
    return kind;
}

private int handleState15Char7F() {
    if (curChar == 92)
       jjstateSet[jjnewStateCnt++] = 16;
    return jjnewStateCnt;
}

private int handleState16Char7F() {
    jjCheckNAddStates(10, 12);
    return jjnewStateCnt;
}

private int handleState17Char7F(long l, int kind) {
    if ((0xffffffffefffffffL & l) != 0L)
       jjCheckNAddStates(10, 12);
    return kind;
}

private int handleState23Char7F(long l) {
    if ((0x2000000020L & l) != 0L)
       jjAddStates(29, 31);
    return jjnewStateCnt;
}

private int handleState47Char7F() {
    if (curChar == 98)
       jjAddStates(32, 33);
    return jjnewStateCnt;
}

private int handleState50Char7F() {
    if (curChar == 120)
       jjCheckNAddTwoStates(51, 52);
    return jjnewStateCnt;
}

private int handleState52Char7F(long l, int kind) {
    if ((0x7e0000007eL & l) == 0L)
       return kind;
    if (kind > 21)
       kind = 21;
    jjCheckNAdd(52);
    return kind;
}

private int handleState53Char7F() {
    if (curChar == 111)
       jjAddStates(34, 35);
    return jjnewStateCnt;
}

// High character handlers
private int handleHighCharStates(int i2, long l2) {
    if ((jjbitVec0[i2] & l2) != 0L)
       jjCheckNAddStates(10, 12);
    return jjnewStateCnt;
}

private int handleHighCharState1(int i2, long l2) {
    if ((jjbitVec0[i2] & l2) != 0L)
       jjAddStates(27, 28);
    return jjnewStateCnt;
}