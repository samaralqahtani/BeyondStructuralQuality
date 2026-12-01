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
            handleState56Low(l, kind);
            break;
         case 1:
            handleState1Low(l);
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
         case 17:
         case 18:
         case 19:
         case 20:
         case 21:
         case 22:
         case 23:
         case 24:
         case 25:
         case 26:
         case 27:
         case 28:
         case 29:
         case 30:
         case 31:
         case 32:
         case 33:
         case 34:
         case 35:
         case 36:
         case 37:
         case 38:
         case 39:
         case 40:
         case 41:
         case 42:
         case 43:
         case 44:
         case 45:
         case 46:
         case 48:
         case 49:
         case 51:
         case 52:
         case 54:
         case 55:
            handleNumericStates(l, kind);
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
            handleMediumState56(l, kind);
            break;
         case 1:
            handleMediumState1();
            break;
         case 3:
         case 4:
         case 5:
         case 6:
         case 7:
         case 8:
            handleIdentifierStates(l, kind);
            break;
         case 9:
         case 10:
            handleMediumState9_10(l, kind);
            break;
         case 12:
         case 13:
            handleMediumState12_13(l, kind);
            break;
         case 15:
         case 16:
         case 17:
            handleStringStates(l);
            break;
         case 23:
         case 47:
         case 50:
         case 52:
         case 53:
            handleSpecialStates(l, kind);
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
            handleHighStates(i2, l2);
            break;
         case 1:
            handleHighState1(i2, l2);
            break;
      }
   } while(i != startsAt);
}

// State handling methods
private void handleState0(long l, int kind) {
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

private void handleState56Low(long l, int kind) {
   if ((0xfffffffbffffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
   else if (curChar == 34) {
      if (kind > 30)
         kind = 30;
   }
}

private void handleState1Low(long l) {
   if ((0xfffffffffffffbffL & l) != 0L)
      jjCheckNAddTwoStates(1, 2);
}

private void handleState2(int kind) {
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

private void handleState11() {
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

private void handleState14() {
   if (curChar == 34)
      jjCheckNAddStates(10, 12);
}

private void handleNumericStates(long l, int kind) {
   // Consolidated handling for numeric-related states
   if ((0x280000000000L & l) != 0L) {
      // Handle various numeric state transitions
      if (jjstateSet[--i] == 19 || jjstateSet[--i] == 24 || 
          jjstateSet[--i] == 48 || jjstateSet[--i] == 51 || 
          jjstateSet[--i] == 54) {
         // Add appropriate states based on specific state
      }
   }
}

private void handleMediumState0(long l, int kind) {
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

private void handleMediumState56(long l, int kind) {
   if ((0xffffffffefffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
   else if (curChar == 92)
      jjstateSet[jjnewStateCnt++] = 16;
}

private void handleMediumState1() {
   jjAddStates(27, 28);
}

private void handleIdentifierStates(long l, int kind) {
   // Handle identifier-related states (cases 3-8)
   switch(curChar) {
      case 73:
         jjstateSet[jjnewStateCnt++] = 4;
         break;
      case 78:
         if (jjstateSet[--i] == 3) {
            jjstateSet[jjnewStateCnt++] = 5;
         } else if (jjstateSet[--i] == 6) {
            jjstateSet[jjnewStateCnt++] = 7;
         }
         break;
      case 70:
         if (jjstateSet[--i] == 5 && kind > 26)
            kind = 26;
         break;
      case 97:
         if (jjstateSet[--i] == 7)
            jjstateSet[jjnewStateCnt++] = 8;
         break;
      case 78: // Second N check
         if (jjstateSet[--i] == 8 && kind > 27)
            kind = 27;
         break;
   }
}

private void handleMediumState9_10(long l, int kind) {
   if (((jjstateSet[--i] == 9) ? 0x17fffffe07fffffeL : 0x17fffffe87fffffeL) & l) == 0L)
      return;
   if (kind > 28)
      kind = 28;
   jjCheckNAdd(10);
}

private void handleMediumState12_13(long l, int kind) {
   long mask = (jjstateSet[--i] == 12) ? 0x7fffffe07fffffeL : 0x7fffffe87fffffeL;
   if ((mask & l) == 0L)
      return;
   if (kind > 29)
      kind = 29;
   jjCheckNAdd(13);
}

private void handleStringStates(long l) {
   switch(jjstateSet[--i]) {
      case 15:
         if (curChar == 92)
            jjstateSet[jjnewStateCnt++] = 16;
         break;
      case 16:
         jjCheckNAddStates(10, 12);
         break;
      case 17:
         if ((0xffffffffefffffffL & l) != 0L)
            jjCheckNAddStates(10, 12);
         break;
   }
}

private void handleSpecialStates(long l, int kind) {
   switch(jjstateSet[--i]) {
      case 23:
         if ((0x2000000020L & l) != 0L)
            jjAddStates(29, 31);
         break;
      case 47:
         if (curChar == 98)
            jjAddStates(32, 33);
         break;
      case 50:
         if (curChar == 120)
            jjCheckNAddTwoStates(51, 52);
         break;
      case 52:
         if ((0x7e0000007eL & l) == 0L)
            return;
         if (kind > 21)
            kind = 21;
         jjCheckNAdd(52);
         break;
      case 53:
         if (curChar == 111)
            jjAddStates(34, 35);
         break;
   }
}

private void handleHighStates(int i2, long l2) {
   if ((jjbitVec0[i2] & l2) != 0L)
      jjCheckNAddStates(10, 12);
}

private void handleHighState1(int i2, long l2) {
   if ((jjbitVec0[i2] & l2) != 0L)
      jjAddStates(27, 28);
}