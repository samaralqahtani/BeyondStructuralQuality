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
         
      processCharacter(kind);
      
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

private void processCharacter(int kind) {
   if (curChar < 64) {
      processLowCharacter(kind);
   } else if (curChar < 128) {
      processMidCharacter(kind);
   } else {
      processHighCharacter(kind);
   }
}

private void processLowCharacter(int kind) {
   long l = 1L << curChar;
   int i = jjnewStateCnt;
   int startsAt = 0;
   
   do
   {
      switch(jjstateSet[--i])
      {
         case 0:
            handleState0(l, kind);
            break;
         case 56:
            handleState56Low(l, kind);
            break;
         case 1:
            handleState1Low(l, kind);
            break;
         case 2:
            handleState2(l, kind);
            break;
         case 9:
            handleState9(l, kind);
            break;
         case 10:
            handleState10(l, kind);
            break;
         case 11:
            handleState11(l, kind);
            break;
         case 13:
            handleState13(l, kind);
            break;
         case 14:
            handleState14(l, kind);
            break;
         case 16:
            handleState16(kind);
            break;
         case 17:
            handleState17Low(l, kind);
            break;
         case 18:
            handleState18(l, kind);
            break;
         case 19:
            handleState19(l, kind);
            break;
         case 20:
            handleState20(l, kind);
            break;
         case 21:
            handleState21(l, kind);
            break;
         case 22:
            handleState22(l, kind);
            break;
         case 24:
            handleState24(l, kind);
            break;
         case 25:
            handleState25(l, kind);
            break;
         case 26:
            handleState26(l, kind);
            break;
         case 27:
            handleState27(l, kind);
            break;
         case 28:
            handleState28(l, kind);
            break;
         case 29:
            handleState29(l, kind);
            break;
         case 30:
            handleState30(l, kind);
            break;
         case 31:
            handleState31(l, kind);
            break;
         case 32:
            handleState32(l, kind);
            break;
         case 33:
            handleState33(l, kind);
            break;
         case 34:
            handleState34(l, kind);
            break;
         case 35:
            handleState35(l, kind);
            break;
         case 36:
            handleState36(l, kind);
            break;
         case 37:
            handleState37(l, kind);
            break;
         case 38:
            handleState38(l, kind);
            break;
         case 39:
            handleState39(l, kind);
            break;
         case 40:
            handleState40(l, kind);
            break;
         case 41:
            handleState41(l, kind);
            break;
         case 42:
            handleState42(l, kind);
            break;
         case 43:
            handleState43(l, kind);
            break;
         case 44:
            handleState44(l, kind);
            break;
         case 45:
            handleState45(l, kind);
            break;
         case 46:
            handleState46(l, kind);
            break;
         case 48:
            handleState48(l, kind);
            break;
         case 49:
            handleState49(l, kind);
            break;
         case 51:
            handleState51(l, kind);
            break;
         case 52:
            handleState52(l, kind);
            break;
         case 54:
            handleState54(l, kind);
            break;
         case 55:
            handleState55(l, kind);
            break;
         default : break;
      }
   } while(i != startsAt);
}

private void processMidCharacter(int kind) {
   long l = 1L << (curChar & 077);
   int i = jjnewStateCnt;
   int startsAt = 0;
   
   do
   {
      switch(jjstateSet[--i])
      {
         case 0:
            handleMidState0(l, kind);
            break;
         case 56:
            handleMidState56(l, kind);
            break;
         case 1:
            handleMidState1(l, kind);
            break;
         case 3:
            handleMidState3(l, kind);
            break;
         case 4:
            handleMidState4(l, kind);
            break;
         case 5:
            handleMidState5(l, kind);
            break;
         case 6:
            handleMidState6(l, kind);
            break;
         case 7:
            handleMidState7(l, kind);
            break;
         case 8:
            handleMidState8(l, kind);
            break;
         case 9:
            handleMidState9(l, kind);
            break;
         case 10:
            handleMidState10(l, kind);
            break;
         case 12:
            handleMidState12(l, kind);
            break;
         case 13:
            handleMidState13(l, kind);
            break;
         case 15:
            handleMidState15(l, kind);
            break;
         case 16:
            handleMidState16(l, kind);
            break;
         case 17:
            handleMidState17(l, kind);
            break;
         case 23:
            handleMidState23(l, kind);
            break;
         case 47:
            handleMidState47(l, kind);
            break;
         case 50:
            handleMidState50(l, kind);
            break;
         case 52:
            handleMidState52(l, kind);
            break;
         case 53:
            handleMidState53(l, kind);
            break;
         default : break;
      }
   } while(i != startsAt);
}

private void processHighCharacter(int kind) {
   int i2 = (curChar & 0xff) >> 6;
   long l2 = 1L << (curChar & 077);
   int i = jjnewStateCnt;
   int startsAt = 0;
   
   do
   {
      switch(jjstateSet[--i])
      {
         case 56:
         case 17:
         case 16:
            handleHighStates(i2, l2, kind);
            break;
         case 1:
            handleHighState1(i2, l2, kind);
            break;
         default : break;
      }
   } while(i != startsAt);
}

// State handling methods - grouped by functionality
private void handleState0(long l, int kind) {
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
}

private void handleState56Low(long l, int kind) {
   if ((0xfffffffbffffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
   else if (curChar == 34)
   {
      if (kind > 30)
         kind = 30;
   }
}

private void handleState1Low(long l, int kind) {
   if ((0xfffffffffffffbffL & l) != 0L)
      jjCheckNAddTwoStates(1, 2);
}

private void handleState2(long l, int kind) {
   if (curChar == 10 && kind > 1)
      kind = 1;
}

private void handleState9(long l, int kind) {
   if ((0x7000ecca00000000L & l) == 0L)
      return;
   if (kind > 28)
      kind = 28;
   jjCheckNAdd(10);
}

private void handleState10(long l, int kind) {
   if ((0x73ff6cca00000000L & l) == 0L)
      return;
   if (kind > 28)
      kind = 28;
   jjCheckNAdd(10);
}

private void handleState11(long l, int kind) {
   if (curChar == 63)
      jjstateSet[jjnewStateCnt++] = 12;
}

private void handleState13(long l, int kind) {
   if ((0x3ff608000000000L & l) == 0L)
      return;
   if (kind > 29)
      kind = 29;
   jjstateSet[jjnewStateCnt++] = 13;
}

private void handleState14(long l, int kind) {
   if (curChar == 34)
      jjCheckNAddStates(10, 12);
}

private void handleState16(int kind) {
   jjCheckNAddStates(10, 12);
}

private void handleState17Low(long l, int kind) {
   if ((0xfffffffbffffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
}

private void handleState18(long l, int kind) {
   if (curChar == 34 && kind > 30)
      kind = 30;
}

private void handleState19(long l, int kind) {
   if ((0x280000000000L & l) != 0L)
      jjAddStates(13, 21);
}

private void handleState20(long l, int kind) {
   if (curChar == 48)
      jjCheckNAdd(21);
}

private void handleState21(long l, int kind) {
   if (curChar == 46)
      jjCheckNAdd(22);
}

private void handleState22(long l, int kind) {
   if ((0x3ff000000000000L & l) != 0L)
      jjCheckNAddTwoStates(22, 23);
}

private void handleState24(long l, int kind) {
   if ((0x280000000000L & l) != 0L)
      jjAddStates(25, 26);
}

private void handleState25(long l, int kind) {
   if (curChar == 48 && kind > 19)
      kind = 19;
}

private void handleState26(long l, int kind) {
   if ((0x3fe000000000000L & l) == 0L)
      return;
   if (kind > 19)
      kind = 19;
   jjCheckNAdd(27);
}

private void handleState27(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 19)
      kind = 19;
   jjCheckNAdd(27);
}

private void handleState28(long l, int kind) {
   if ((0x3fe000000000000L & l) != 0L)
      jjCheckNAddTwoStates(29, 21);
}

private void handleState29(long l, int kind) {
   if ((0x3ff000000000000L & l) != 0L)
      jjCheckNAddTwoStates(29, 21);
}

private void handleState30(long l, int kind) {
   if (curChar == 48 && kind > 23)
      kind = 23;
}

private void handleState31(long l, int kind) {
   if ((0x3fe000000000000L & l) == 0L)
      return;
   if (kind > 23)
      kind = 23;
   jjCheckNAdd(32);
}

private void handleState32(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 23)
      kind = 23;
   jjCheckNAdd(32);
}

private void handleState33(long l, int kind) {
   if (curChar == 48)
      jjCheckNAdd(34);
}

private void handleState34(long l, int kind) {
   if (curChar == 47)
      jjstateSet[jjnewStateCnt++] = 35;
}

private void handleState35(long l, int kind) {
   if ((0x3fe000000000000L & l) == 0L)
      return;
   if (kind > 24)
      kind = 24;
   jjCheckNAdd(36);
}

private void handleState36(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 24)
      kind = 24;
   jjCheckNAdd(36);
}

private void handleState37(long l, int kind) {
   if ((0x3fe000000000000L & l) != 0L)
      jjCheckNAddTwoStates(38, 34);
}

private void handleState38(long l, int kind) {
   if ((0x3ff000000000000L & l) != 0L)
      jjCheckNAddTwoStates(38, 34);
}

private void handleState39(long l, int kind) {
   if (curChar == 48)
      jjCheckNAdd(40);
}

private void handleState40(long l, int kind) {
   if (curChar == 46)
      jjCheckNAdd(41);
}

private void handleState41(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 25)
      kind = 25;
   jjCheckNAdd(41);
}

private void handleState42(long l, int kind) {
   if ((0x3fe000000000000L & l) != 0L)
      jjCheckNAddTwoStates(43, 40);
}

private void handleState43(long l, int kind) {
   if ((0x3ff000000000000L & l) != 0L)
      jjCheckNAddTwoStates(43, 40);
}

private void handleState44(long l, int kind) {
   if (curChar != 48)
      return;
   if (kind > 23)
      kind = 23;
   jjCheckNAddStates(7, 9);
}

private void handleState45(long l, int kind) {
   if ((0x3fe000000000000L & l) == 0L)
      return;
   if (kind > 23)
      kind = 23;
   jjCheckNAddStates(0, 6);
}

private void handleState46(long l, int kind) {
   if (curChar == 35)
      jjAddStates(22, 24);
}

private void handleState48(long l, int kind) {
   if ((0x280000000000L & l) != 0L)
      jjCheckNAdd(49);
}

private void handleState49(long l, int kind) {
   if ((0x3000000000000L & l) == 0L)
      return;
   if (kind > 20)
      kind = 20;
   jjCheckNAdd(49);
}

private void handleState51(long l, int kind) {
   if ((0x280000000000L & l) != 0L)
      jjCheckNAdd(52);
}

private void handleState52(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 21)
      kind = 21;
   jjCheckNAdd(52);
}

private void handleState54(long l, int kind) {
   if ((0x280000000000L & l) != 0L)
      jjCheckNAdd(55);
}

private void handleState55(long l, int kind) {
   if ((0xff000000000000L & l) == 0L)
      return;
   if (kind > 22)
      kind = 22;
   jjCheckNAdd(55);
}

// Mid character state handlers
private void handleMidState0(long l, int kind) {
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
}

private void handleMidState56(long l, int kind) {
   if ((0xffffffffefffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
   else if (curChar == 92)
      jjstateSet[jjnewStateCnt++] = 16;
}

private void handleMidState1(long l, int kind) {
   jjAddStates(27, 28);
}

private void handleMidState3(long l, int kind) {
   if (curChar == 73)
      jjstateSet[jjnewStateCnt++] = 4;
}

private void handleMidState4(long l, int kind) {
   if (curChar == 78)
      jjstateSet[jjnewStateCnt++] = 5;
}

private void handleMidState5(long l, int kind) {
   if (curChar == 70 && kind > 26)
      kind = 26;
}

private void handleMidState6(long l, int kind) {
   if (curChar == 78)
      jjstateSet[jjnewStateCnt++] = 7;
}

private void handleMidState7(long l, int kind) {
   if (curChar == 97)
      jjstateSet[jjnewStateCnt++] = 8;
}

private void handleMidState8(long l, int kind) {
   if (curChar == 78 && kind > 27)
      kind = 27;
}

private void handleMidState9(long l, int kind) {
   if ((0x17fffffe07fffffeL & l) == 0L)
      return;
   if (kind > 28)
      kind = 28;
   jjCheckNAdd(10);
}

private void handleMidState10(long l, int kind) {
   if ((0x17fffffe87fffffeL & l) == 0L)
      return;
   if (kind > 28)
      kind = 28;
   jjCheckNAdd(10);
}

private void handleMidState12(long l, int kind) {
   if ((0x7fffffe07fffffeL & l) == 0L)
      return;
   if (kind > 29)
      kind = 29;
   jjCheckNAdd(13);
}

private void handleMidState13(long l, int kind) {
   if ((0x7fffffe87fffffeL & l) == 0L)
      return;
   if (kind > 29)
      kind = 29;
   jjCheckNAdd(13);
}

private void handleMidState15(long l, int kind) {
   if (curChar == 92)
      jjstateSet[jjnewStateCnt++] = 16;
}

private void handleMidState16(long l, int kind) {
   jjCheckNAddStates(10, 12);
}

private void handleMidState17(long l, int kind) {
   if ((0xffffffffefffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
}

private void handleMidState23(long l, int kind) {
   if ((0x2000000020L & l) != 0L)
      jjAddStates(29, 31);
}

private void handleMidState47(long l, int kind) {
   if (curChar == 98)
      jjAddStates(32, 33);
}

private void handleMidState50(long l, int kind) {
   if (curChar == 120)
      jjCheckNAddTwoStates(51, 52);
}

private void handleMidState52(long l, int kind) {
   if ((0x7e0000007eL & l) == 0L)
      return;
   if (kind > 21)
      kind = 21;
   jjCheckNAdd(52);
}

private void handleMidState53(long l, int kind) {
   if (curChar == 111)
      jjAddStates(34, 35);
}

// High character state handlers
private void handleHighStates(int i2, long l2, int kind) {
   if ((jjbitVec0[i2] & l2) != 0L)
      jjCheckNAddStates(10, 12);
}

private void handleHighState1(int i2, long l2, int kind) {
   if ((jjbitVec0[i2] & l2) != 0L)
      jjAddStates(27, 28);
}