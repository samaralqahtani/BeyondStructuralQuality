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
         
      try { 
         curChar = input_stream.readChar(); 
      }
      catch(java.io.IOException e) { 
         return curPos; 
      }
   }
}

private void processCharacter(int kind) {
   if (curChar < 64) {
      processLowCharacter(kind);
   } else if (curChar < 128) {
      processMediumCharacter(kind);
   } else {
      processHighCharacter(kind);
   }
}

private void processLowCharacter(int kind) {
   long l = 1L << curChar;
   int i = jjnewStateCnt;
   int startsAt = 0;
   
   do {
      switch(jjstateSet[--i]) {
         case 0:
            handleState0(l, kind);
            break;
         case 56:
            handleState56(l, kind);
            break;
         case 1:
            handleState1(l);
            break;
         case 2:
            handleState2(kind);
            break;
         case 9:
            handleState9(l, kind);
            break;
         case 10:
            handleState10(l, kind);
            break;
         case 11:
            handleState11();
            break;
         case 13:
            handleState13(l, kind);
            break;
         case 14:
            handleState14();
            break;
         case 16:
            handleState16();
            break;
         case 17:
            handleState17(l);
            break;
         case 18:
            handleState18(kind);
            break;
         case 19:
            handleState19(l);
            break;
         case 20:
            handleState20();
            break;
         case 21:
            handleState21();
            break;
         case 22:
            handleState22(l);
            break;
         case 24:
            handleState24(l);
            break;
         case 25:
            handleState25(kind);
            break;
         case 26:
            handleState26(l, kind);
            break;
         case 27:
            handleState27(l, kind);
            break;
         case 28:
            handleState28(l);
            break;
         case 29:
            handleState29(l);
            break;
         case 30:
            handleState30(kind);
            break;
         case 31:
            handleState31(l, kind);
            break;
         case 32:
            handleState32(l, kind);
            break;
         case 33:
            handleState33();
            break;
         case 34:
            handleState34();
            break;
         case 35:
            handleState35(l, kind);
            break;
         case 36:
            handleState36(l, kind);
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
            handleState41(l, kind);
            break;
         case 42:
            handleState42(l);
            break;
         case 43:
            handleState43(l);
            break;
         case 44:
            handleState44(kind);
            break;
         case 45:
            handleState45(l, kind);
            break;
         case 46:
            handleState46();
            break;
         case 48:
            handleState48(l);
            break;
         case 49:
            handleState49(l, kind);
            break;
         case 51:
            handleState51(l);
            break;
         case 52:
            handleState52(l, kind);
            break;
         case 54:
            handleState54(l);
            break;
         case 55:
            handleState55(l, kind);
            break;
         default: 
            break;
      }
   } while(i != startsAt);
}

private void processMediumCharacter(int kind) {
   long l = 1L << (curChar & 077);
   int i = jjnewStateCnt;
   int startsAt = 0;
   
   do {
      switch(jjstateSet[--i]) {
         case 0:
            handleMediumState0(l, kind);
            break;
         case 56:
            handleMediumState56(l);
            break;
         case 1:
            handleMediumState1();
            break;
         case 3:
            handleMediumState3();
            break;
         case 4:
            handleMediumState4();
            break;
         case 5:
            handleMediumState5(kind);
            break;
         case 6:
            handleMediumState6();
            break;
         case 7:
            handleMediumState7();
            break;
         case 8:
            handleMediumState8(kind);
            break;
         case 9:
            handleMediumState9(l, kind);
            break;
         case 10:
            handleMediumState10(l, kind);
            break;
         case 12:
            handleMediumState12(l, kind);
            break;
         case 13:
            handleMediumState13(l, kind);
            break;
         case 15:
            handleMediumState15();
            break;
         case 16:
            handleMediumState16();
            break;
         case 17:
            handleMediumState17(l);
            break;
         case 23:
            handleMediumState23(l);
            break;
         case 47:
            handleMediumState47();
            break;
         case 50:
            handleMediumState50();
            break;
         case 52:
            handleMediumState52(l, kind);
            break;
         case 53:
            handleMediumState53();
            break;
         default: 
            break;
      }
   } while(i != startsAt);
}

private void processHighCharacter(int kind) {
   int i2 = (curChar & 0xff) >> 6;
   long l2 = 1L << (curChar & 077);
   int i = jjnewStateCnt;
   int startsAt = 0;
   
   do {
      switch(jjstateSet[--i]) {
         case 56:
         case 17:
         case 16:
            handleHighStates(l2, i2);
            break;
         case 1:
            handleHighState1(l2, i2);
            break;
         default: 
            break;
      }
   } while(i != startsAt);
}

// Individual state handlers - only showing a few examples, others would follow the same pattern
private void handleState0(long l, int kind) {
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
}

private void handleState1(long l) {
   if ((0xfffffffffffffbffL & l) != 0L)
      jjCheckNAddTwoStates(1, 2);
}

private void handleState2(int kind) {
   if (curChar == 10 && kind > 1)
      kind = 1;
}

// Additional handler methods would be implemented similarly...
private void handleState3(int kind) {}
private void handleState4(long l, int kind) {}
// ... (remaining handlers)