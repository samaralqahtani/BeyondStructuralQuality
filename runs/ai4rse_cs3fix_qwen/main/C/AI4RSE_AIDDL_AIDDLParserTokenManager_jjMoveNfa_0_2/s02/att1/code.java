private int jjMoveNfa_0(int startState, int curPos)
{
   int startsAt = 0;
   jjnewStateCnt = 56;
   int i = 1;
   jjstateSet[0] = startState;
   int kind = 0x7fffffff;
   
   while (true)
   {
      if (++jjround == 0x7fffffff)
         ReInitRounds();
         
      if (curChar < 64)
      {
         kind = processLowCharStates(kind, curPos);
      }
      else if (curChar < 128)
      {
         kind = processMidCharStates(kind, curPos);
      }
      else
      {
         kind = processHighCharStates(kind, curPos);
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
         
      try 
      { 
         curChar = input_stream.readChar(); 
      }
      catch(java.io.IOException e) 
      { 
         return curPos; 
      }
   }
}

private int processLowCharStates(int kind, int curPos)
{
   long l = 1L << curChar;
   int i = jjnewStateCnt;
   int startsAt = 0;
   
   do
   {
      switch(jjstateSet[--i])
      {
         case 0:
            kind = handleState0(l, kind);
            break;
         case 56:
            kind = handleState56(l, kind);
            break;
         case 1:
            handleState1(l);
            break;
         case 2:
            if (curChar == 10 && kind > 1)
               kind = 1;
            break;
         case 9:
            kind = handleState9(l, kind);
            break;
         case 10:
            kind = handleState10(l, kind);
            break;
         case 11:
            if (curChar == 63)
               jjstateSet[jjnewStateCnt++] = 12;
            break;
         case 13:
            kind = handleState13(l, kind);
            break;
         case 14:
            if (curChar == 34)
               jjCheckNAddStates(10, 12);
            break;
         case 16:
            jjCheckNAddStates(10, 12);
            break;
         case 17:
            if ((0xfffffffbffffffffL & l) != 0L)
               jjCheckNAddStates(10, 12);
            break;
         case 18:
            if (curChar == 34 && kind > 30)
               kind = 30;
            break;
         case 19:
            if ((0x280000000000L & l) != 0L)
               jjAddStates(13, 21);
            break;
         case 20:
            if (curChar == 48)
               jjCheckNAdd(21);
            break;
         case 21:
            if (curChar == 46)
               jjCheckNAdd(22);
            break;
         case 22:
            if ((0x3ff000000000000L & l) != 0L)
               jjCheckNAddTwoStates(22, 23);
            break;
         case 24:
            if ((0x280000000000L & l) != 0L)
               jjAddStates(25, 26);
            break;
         case 25:
            if (curChar == 48 && kind > 19)
               kind = 19;
            break;
         case 26:
            kind = handleState26(l, kind);
            break;
         case 27:
            kind = handleState27(l, kind);
            break;
         case 28:
            if ((0x3fe000000000000L & l) != 0L)
               jjCheckNAddTwoStates(29, 21);
            break;
         case 29:
            if ((0x3ff000000000000L & l) != 0L)
               jjCheckNAddTwoStates(29, 21);
            break;
         case 30:
            if (curChar == 48 && kind > 23)
               kind = 23;
            break;
         case 31:
            kind = handleState31(l, kind);
            break;
         case 32:
            kind = handleState32(l, kind);
            break;
         case 33:
            if (curChar == 48)
               jjCheckNAdd(34);
            break;
         case 34:
            if (curChar == 47)
               jjstateSet[jjnewStateCnt++] = 35;
            break;
         case 35:
            kind = handleState35(l, kind);
            break;
         case 36:
            kind = handleState36(l, kind);
            break;
         case 37:
            if ((0x3fe000000000000L & l) != 0L)
               jjCheckNAddTwoStates(38, 34);
            break;
         case 38:
            if ((0x3ff000000000000L & l) != 0L)
               jjCheckNAddTwoStates(38, 34);
            break;
         case 39:
            if (curChar == 48)
               jjCheckNAdd(40);
            break;
         case 40:
            if (curChar == 46)
               jjCheckNAdd(41);
            break;
         case 41:
            kind = handleState41(l, kind);
            break;
         case 42:
            if ((0x3fe000000000000L & l) != 0L)
               jjCheckNAddTwoStates(43, 40);
            break;
         case 43:
            if ((0x3ff000000000000L & l) != 0L)
               jjCheckNAddTwoStates(43, 40);
            break;
         case 44:
            kind = handleState44(l, kind);
            break;
         case 45:
            kind = handleState45(l, kind);
            break;
         case 46:
            if (curChar == 35)
               jjAddStates(22, 24);
            break;
         case 48:
            if ((0x280000000000L & l) != 0L)
               jjCheckNAdd(49);
            break;
         case 49:
            kind = handleState49(l, kind);
            break;
         case 51:
            if ((0x280000000000L & l) != 0L)
               jjCheckNAdd(52);
            break;
         case 52:
            kind = handleState52(l, kind);
            break;
         case 54:
            if ((0x280000000000L & l) != 0L)
               jjCheckNAdd(55);
            break;
         case 55:
            kind = handleState55(l, kind);
            break;
         default : break;
      }
   } while(i != startsAt);
   
   return kind;
}

private int processMidCharStates(int kind, int curPos)
{
   long l = 1L << (curChar & 077);
   int i = jjnewStateCnt;
   int startsAt = 0;
   
   do
   {
      switch(jjstateSet[--i])
      {
         case 0:
            kind = handleMidState0(l, kind);
            break;
         case 56:
            kind = handleMidState56(l, kind);
            break;
         case 1:
            jjAddStates(27, 28);
            break;
         case 3:
            if (curChar == 73)
               jjstateSet[jjnewStateCnt++] = 4;
            break;
         case 4:
            if (curChar == 78)
               jjstateSet[jjnewStateCnt++] = 5;
            break;
         case 5:
            if (curChar == 70 && kind > 26)
               kind = 26;
            break;
         case 6:
            if (curChar == 78)
               jjstateSet[jjnewStateCnt++] = 7;
            break;
         case 7:
            if (curChar == 97)
               jjstateSet[jjnewStateCnt++] = 8;
            break;
         case 8:
            if (curChar == 78 && kind > 27)
               kind = 27;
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
            kind = handleMidState52(l, kind);
            break;
         case 53:
            if (curChar == 111)
               jjAddStates(34, 35);
            break;
         default : break;
      }
   } while(i != startsAt);
   
   return kind;
}

private int processHighCharStates(int kind, int curPos)
{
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
            if ((jjbitVec0[i2] & l2) != 0L)
               jjCheckNAddStates(10, 12);
            break;
         case 1:
            if ((jjbitVec0[i2] & l2) != 0L)
               jjAddStates(27, 28);
            break;
         default : break;
      }
   } while(i != startsAt);
   
   return kind;
}

// Helper methods for state handling
private int handleState0(long l, int kind) {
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
   return kind;
}

private int handleState56(long l, int kind) {
   if ((0xfffffffbffffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
   else if (curChar == 34) {
      if (kind > 30)
         kind = 30;
   }
   return kind;
}

private void handleState1(long l) {
   if ((0xfffffffffffffbffL & l) != 0L)
      jjCheckNAddTwoStates(1, 2);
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

private int handleState13(long l, int kind) {
   if ((0x3ff608000000000L & l) == 0L)
      return kind;
   if (kind > 29)
      kind = 29;
   jjstateSet[jjnewStateCnt++] = 13;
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

private int handleState41(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return kind;
   if (kind > 25)
      kind = 25;
   jjCheckNAdd(41);
   return kind;
}

private int handleState44(long l, int kind) {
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

private int handleState49(long l, int kind) {
   if ((0x3000000000000L & l) == 0L)
      return kind;
   if (kind > 20)
      kind = 20;
   jjCheckNAdd(49);
   return kind;
}

private int handleState52(long l, int kind) {
   if ((0x3ff000000000000L & l) == 0L)
      return kind;
   if (kind > 21)
      kind = 21;
   jjCheckNAdd(52);
   return kind;
}

private int handleState55(long l, int kind) {
   if ((0xff000000000000L & l) == 0L)
      return kind;
   if (kind > 22)
      kind = 22;
   jjCheckNAdd(55);
   return kind;
}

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

private int handleMidState56(long l, int kind) {
   if ((0xffffffffefffffffL & l) != 0L)
      jjCheckNAddStates(10, 12);
   else if (curChar == 92)
      jjstateSet[jjnewStateCnt++] = 16;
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

private int handleMidState52(long l, int kind) {
   if ((0x7e0000007eL & l) == 0L)
      return kind;
   if (kind > 21)
      kind = 21;
   jjCheckNAdd(52);
   return kind;
}