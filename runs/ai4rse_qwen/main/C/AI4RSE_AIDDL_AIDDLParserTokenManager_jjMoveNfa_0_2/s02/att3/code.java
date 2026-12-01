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
         
      processCharacterByRange(kind);
      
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

private void processCharacterByRange(int kind) {
   if (curChar < 64) {
      processLowRange(kind);
   } else if (curChar < 128) {
      processMidRange(kind);
   } else {
      processHighRange(kind);
   }
}

private void processLowRange(int kind) {
   long l = 1L << curChar;
   int i = jjnewStateCnt;
   int startsAt = 56 - jjnewStateCnt;
   
   do {
      switch(jjstateSet[--i]) {
         case 0: processState0(l, kind); break;
         case 56: processState56(l, kind); break;
         case 1: processState1(l); break;
         case 2: processState2(kind); break;
         case 9: processState9(l, kind); break;
         case 10: processState10(l, kind); break;
         case 11: processState11(); break;
         case 13: processState13(l, kind); break;
         case 14: processState14(); break;
         case 16: processState16(); break;
         case 17: processState17(l); break;
         case 18: processState18(kind); break;
         case 19: processState19(l); break;
         case 20: processState20(); break;
         case 21: processState21(); break;
         case 22: processState22(l); break;
         case 24: processState24(l); break;
         case 25: processState25(kind); break;
         case 26: processState26(l, kind); break;
         case 27: processState27(l, kind); break;
         case 28: processState28(l); break;
         case 29: processState29(l); break;
         case 30: processState30(kind); break;
         case 31: processState31(l, kind); break;
         case 32: processState32(l, kind); break;
         case 33: processState33(); break;
         case 34: processState34(); break;
         case 35: processState35(l, kind); break;
         case 36: processState36(l, kind); break;
         case 37: processState37(l); break;
         case 38: processState38(l); break;
         case 39: processState39(); break;
         case 40: processState40(); break;
         case 41: processState41(l, kind); break;
         case 42: processState42(l); break;
         case 43: processState43(l); break;
         case 44: processState44(kind); break;
         case 45: processState45(l, kind); break;
         case 46: processState46(); break;
         case 48: processState48(l); break;
         case 49: processState49(l, kind); break;
         case 51: processState51(l); break;
         case 52: processState52(l, kind); break;
         case 54: processState54(l); break;
         case 55: processState55(l, kind); break;
         default: break;
      }
   } while(i != startsAt);
}

private void processMidRange(int kind) {
   long l = 1L << (curChar & 077);
   int i = jjnewStateCnt;
   int startsAt = 56 - jjnewStateCnt;
   
   do {
      switch(jjstateSet[--i]) {
         case 0: processMidState0(l, kind); break;
         case 56: processMidState56(l, kind); break;
         case 1: processMidState1(); break;
         case 3: processMidState3(); break;
         case 4: processMidState4(); break;
         case 5: processMidState5(kind); break;
         case 6: processMidState6(); break;
         case 7: processMidState7(); break;
         case 8: processMidState8(kind); break;
         case 9: processMidState9(l, kind); break;
         case 10: processMidState10(l, kind); break;
         case 12: processMidState12(l, kind); break;
         case 13: processMidState13(l, kind); break;
         case 15: processMidState15(); break;
         case 16: processMidState16(); break;
         case 17: processMidState17(l); break;
         case 23: processMidState23(l); break;
         case 47: processMidState47(); break;
         case 50: processMidState50(); break;
         case 52: processMidState52(l, kind); break;
         case 53: processMidState53(); break;
         default: break;
      }
   } while(i != startsAt);
}

private void processHighRange(int kind) {
   int i2 = (curChar & 0xff) >> 6;
   long l2 = 1L << (curChar & 077);
   int i = jjnewStateCnt;
   int startsAt = 56 - jjnewStateCnt;
   
   do {
      switch(jjstateSet[--i]) {
         case 56:
         case 17:
         case 16:
            processHighStates(l2, i2);
            break;
         case 1:
            processHighState1(l2, i2);
            break;
         default: break;
      }
   } while(i != startsAt);
}

// Individual state processing methods
private void processState0(long l, int kind) {
   if ((0x7000ecca00000000L & l) != 0L) {
      if (kind > 28)
         kind = 28;
      jjCheckNAdd(10);
   } else if ((0x3fe000000000000L & l) != 0L) {
      if (kind > 23)
         kind = 23;
      jjCheckNAddStates(0, 6);
   } else if (curChar == 48) {
      if (kind > 23)
         kind = 23;
      jjCheckNAddStates(7, 9);
   } else if (curChar == 34)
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

private void processState56(long l, int kind) {
   if ((0xfffffffbffffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
   else if (curChar == 34) {
      if (kind > 30)
         kind = 30;
   }
}

private void processState1(long l) {
   if ((0xfffffffffffffbffL & l) != 0L)
      jjCheckNAddTwoStates(1, 2);
}

private void processState2(int kind) {
   if (curChar == 10 && kind > 1)
      kind = 1;
}

private void processState9(long l, int kind) {
   if ((0x7000ecca00000000L & l) == 0L)
      return;
   if (kind > 28)
      kind = 28;
   jjCheckNAdd(10);
}

private void processState10(long l, int kind) {
   if ((0x73ff6cca00000000L & l) == 0L)
      return;
   if (kind > 28)
      kind = 28;
   jjCheckNAdd(10);
}

private void processState11() {
   if (curChar == 63)
      jjstateSet[jjnewStateCnt++] = 12;
}

private void processState13(long l, int kind) {
   if ((0x3ff608000000000L & l) == 0L)
      return;
   if (kind > 29)
      kind = 29;
   jjstateSet[jjnewStateCnt++] = 13;
}

private void processState14() {
   if (curChar == 34)
      jjCheckNAddStates(10, 12);
}

private void processState16() {
   jjCheckNAddStates(10, 12);
}

private void processState17(long l) {
   if ((0xfffffffbffffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
}

private void processState18(int kind) {
   if (curChar == 34 && kind > 30)
      kind = 30;
}

private void processState19(long l) {
   if ((0x280000000000L & l) != 0L)
      jjAddStates(13, 21);
}

private void processState20() {
   if (curChar == 48)
      jjCheckNAdd(21);
}

private void processState21() {
   if (curChar == 46)
      jjCheckNAdd(22);
}

private void processState22(long l) {
   if ((0x3ff000000000000L & l) != 0L)
      jjCheckNAddTwoStates(22, 23);
}

private void processState24(long l) {
   if ((0x280000000000L & l) != 0L)
      jjAddStates(25, 26);
}

private void processState25(int kind) {
   if (curChar == 48 && kind > 19)
      kind = 19;
}

private void processState26(long l, int kind) {
   if ((0x3fe000000000000L & l) == 0L)
      return;
   if (kind > 19)
      kind = 19;
   jjCheckNAdd(27);
}

private void processState27(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 19)
      kind = 19;
   jjCheckNAdd(27);
}

private void processState28(long l) {
   if ((0x3fe000000000000L & l) != 0L)
      jjCheckNAddTwoStates(29, 21);
}

private void processState29(long l) {
   if ((0x3ff000000000000L & l) != 0L)
      jjCheckNAddTwoStates(29, 21);
}

private void processState30(int kind) {
   if (curChar == 48 && kind > 23)
      kind = 23;
}

private void processState31(long l, int kind) {
   if ((0x3fe000000000000L & l) == 0L)
      return;
   if (kind > 23)
      kind = 23;
   jjCheckNAdd(32);
}

private void processState32(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 23)
      kind = 23;
   jjCheckNAdd(32);
}

private void processState33() {
   if (curChar == 48)
      jjCheckNAdd(34);
}

private void processState34() {
   if (curChar == 47)
      jjstateSet[jjnewStateCnt++] = 35;
}

private void processState35(long l, int kind) {
   if ((0x3fe000000000000L & l) == 0L)
      return;
   if (kind > 24)
      kind = 24;
   jjCheckNAdd(36);
}

private void processState36(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 24)
      kind = 24;
   jjCheckNAdd(36);
}

private void processState37(long l) {
   if ((0x3fe000000000000L & l) != 0L)
      jjCheckNAddTwoStates(38, 34);
}

private void processState38(long l) {
   if ((0x3ff000000000000L & l) != 0L)
      jjCheckNAddTwoStates(38, 34);
}

private void processState39() {
   if (curChar == 48)
      jjCheckNAdd(40);
}

private void processState40() {
   if (curChar == 46)
      jjCheckNAdd(41);
}

private void processState41(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 25)
      kind = 25;
   jjCheckNAdd(41);
}

private void processState42(long l) {
   if ((0x3fe000000000000L & l) != 0L)
      jjCheckNAddTwoStates(43, 40);
}

private void processState43(long l) {
   if ((0x3ff000000000000L & l) != 0L)
      jjCheckNAddTwoStates(43, 40);
}

private void processState44(int kind) {
   if (curChar != 48)
      return;
   if (kind > 23)
      kind = 23;
   jjCheckNAddStates(7, 9);
}

private void processState45(long l, int kind) {
   if ((0x3fe000000000000L & l) == 0L)
      return;
   if (kind > 23)
      kind = 23;
   jjCheckNAddStates(0, 6);
}

private void processState46() {
   if (curChar == 35)
      jjAddStates(22, 24);
}

private void processState48(long l) {
   if ((0x280000000000L & l) != 0L)
      jjCheckNAdd(49);
}

private void processState49(long l, int kind) {
   if ((0x3000000000000L & l) == 0L)
      return;
   if (kind > 20)
      kind = 20;
   jjCheckNAdd(49);
}

private void processState51(long l) {
   if ((0x280000000000L & l) != 0L)
      jjCheckNAdd(52);
}

private void processState52(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return;
   if (kind > 21)
      kind = 21;
   jjCheckNAdd(52);
}

private void processState54(long l) {
   if ((0x280000000000L & l) != 0L)
      jjCheckNAdd(55);
}

private void processState55(long l, int kind) {
   if ((0xff000000000000L & l) == 0L)
      return;
   if (kind > 22)
      kind = 22;
   jjCheckNAdd(55);
}

// Mid-range processing methods
private void processMidState0(long l, int kind) {
   if ((0x17fffffe07fffffeL & l) != 0L) {
      if (kind > 28)
         kind = 28;
      jjCheckNAdd(10);
   }
   if (curChar == 78)
      jjstateSet[jjnewStateCnt++] = 7;
   else if (curChar == 73)
      jjstateSet[jjnewStateCnt++] = 4;
}

private void processMidState56(long l, int kind) {
   if ((0xffffffffefffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
   else if (curChar == 92)
      jjstateSet[jjnewStateCnt++] = 16;
}

private void processMidState1() {
   jjAddStates(27, 28);
}

private void processMidState3() {
   if (curChar == 73)
      jjstateSet[jjnewStateCnt++] = 4;
}

private void processMidState4() {
   if (curChar == 78)
      jjstateSet[jjnewStateCnt++] = 5;
}

private void processMidState5(int kind) {
   if (curChar == 70 && kind > 26)
      kind = 26;
}

private void processMidState6() {
   if (curChar == 78)
      jjstateSet[jjnewStateCnt++] = 7;
}

private void processMidState7() {
   if (curChar == 97)
      jjstateSet[jjnewStateCnt++] = 8;
}

private void processMidState8(int kind) {
   if (curChar == 78 && kind > 27)
      kind = 27;
}

private void processMidState9(long l, int kind) {
   if ((0x17fffffe07fffffeL & l) == 0L)
      return;
   if (kind > 28)
      kind = 28;
   jjCheckNAdd(10);
}

private void processMidState10(long l, int kind) {
   if ((0x17fffffe87fffffeL & l) == 0L)
      return;
   if (kind > 28)
      kind = 28;
   jjCheckNAdd(10);
}

private void processMidState12(long l, int kind) {
   if ((0x7fffffe07fffffeL & l) == 0L)
      return;
   if (kind > 29)
      kind = 29;
   jjCheckNAdd(13);
}

private void processMidState13(long l, int kind) {
   if ((0x7fffffe87fffffeL & l) == 0L)
      return;
   if (kind > 29)
      kind = 29;
   jjCheckNAdd(13);
}

private void processMidState15() {
   if (curChar == 92)
      jjstateSet[jjnewStateCnt++] = 16;
}

private void processMidState16() {
   jjCheckNAddStates(10, 12);
}

private void processMidState17(long l) {
   if ((0xffffffffefffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
}

private void processMidState23(long l) {
   if ((0x2000000020L & l) != 0L)
      jjAddStates(29, 31);
}

private void processMidState47() {
   if (curChar == 98)
      jjAddStates(32, 33);
}

private void processMidState50() {
   if (curChar == 120)
      jjCheckNAddTwoStates(51, 52);
}

private void processMidState52(long l, int kind) {
   if ((0x7e0000007eL & l) == 0L)
      return;
   if (kind > 21)
      kind = 21;
   jjCheckNAdd(52);
}

private void processMidState53() {
   if (curChar == 111)
      jjAddStates(34, 35);
}

// High-range processing methods
private void processHighStates(long l2, int i2) {
   if ((jjbitVec0[i2] & l2) != 0L)
      jjCheckNAddStates(10, 12);
}

private void processHighState1(long l2, int i2) {
   if ((jjbitVec0[i2] & l2) != 0L)
      jjAddStates(27, 28);
}