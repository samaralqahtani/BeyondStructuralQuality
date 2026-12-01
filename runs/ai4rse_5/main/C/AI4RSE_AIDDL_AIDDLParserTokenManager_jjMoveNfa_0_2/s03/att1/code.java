private int jjMoveNfa_0(int startState, int curPos)
{
   int startsAt = 0;
   int i = 1;
   int kind = Integer.MAX_VALUE;

   jjnewStateCnt = 56;
   jjstateSet[0] = startState;

   for (;;)
   {
      advanceRound();

      do
      {
         int state = jjstateSet[--i];
         kind = processNfaState(state, kind);
      }
      while (i != startsAt);

      if (kind != Integer.MAX_VALUE)
      {
         jjmatchedKind = kind;
         jjmatchedPos = curPos;
         kind = Integer.MAX_VALUE;
      }

      ++curPos;
      i = jjnewStateCnt;
      startsAt = 56 - (jjnewStateCnt = startsAt);

      if (i == startsAt || !readNextChar())
         return curPos;
   }
}

private void advanceRound()
{
   if (++jjround == Integer.MAX_VALUE)
      ReInitRounds();
}

private boolean readNextChar()
{
   try
   {
      curChar = input_stream.readChar();
      return true;
   }
   catch (java.io.IOException e)
   {
      return false;
   }
}

private int processNfaState(int state, int kind)
{
   if (curChar < 64)
      return processLowAsciiState(state, 1L << curChar, kind);

   if (curChar < 128)
      return processHighAsciiState(state, 1L << (curChar & 077), kind);

   return processUnicodeState(state, kind);
}

private int processLowAsciiState(int state, long mask, int kind)
{
   switch (state)
   {
      case 0:
         return processLowAsciiInitialState(mask, kind);

      case 56:
         if ((0xfffffffbffffffffL & mask) != 0L)
            jjCheckNAddStates(10, 12);
         else if (curChar == 34)
            kind = lowerKind(kind, 30);
         break;

      case 1:
         if ((0xfffffffffffffbffL & mask) != 0L)
            jjCheckNAddTwoStates(1, 2);
         break;

      case 2:
         if (curChar == 10)
            kind = lowerKind(kind, 1);
         break;

      case 9:
         if ((0x7000ecca00000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }
         break;

      case 10:
         if ((0x73ff6cca00000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }
         break;

      case 11:
         if (curChar == 63)
            addState(12);
         break;

      case 13:
         if ((0x3ff608000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 29);
            addState(13);
         }
         break;

      case 14:
         if (curChar == 34)
            jjCheckNAddStates(10, 12);
         break;

      case 16:
         jjCheckNAddStates(10, 12);
         break;

      case 17:
         if ((0xfffffffbffffffffL & mask) != 0L)
            jjCheckNAddStates(10, 12);
         break;

      case 18:
         if (curChar == 34)
            kind = lowerKind(kind, 30);
         break;

      case 19:
         if ((0x280000000000L & mask) != 0L)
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
         if ((0x3ff000000000000L & mask) != 0L)
            jjCheckNAddTwoStates(22, 23);
         break;

      case 24:
         if ((0x280000000000L & mask) != 0L)
            jjAddStates(25, 26);
         break;

      case 25:
         if (curChar == 48)
            kind = lowerKind(kind, 19);
         break;

      case 26:
         if ((0x3fe000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 19);
            jjCheckNAdd(27);
         }
         break;

      case 27:
         if ((0x3ff000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 19);
            jjCheckNAdd(27);
         }
         break;

      case 28:
         if ((0x3fe000000000000L & mask) != 0L)
            jjCheckNAddTwoStates(29, 21);
         break;

      case 29:
         if ((0x3ff000000000000L & mask) != 0L)
            jjCheckNAddTwoStates(29, 21);
         break;

      case 30:
         if (curChar == 48)
            kind = lowerKind(kind, 23);
         break;

      case 31:
         if ((0x3fe000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 23);
            jjCheckNAdd(32);
         }
         break;

      case 32:
         if ((0x3ff000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 23);
            jjCheckNAdd(32);
         }
         break;

      case 33:
         if (curChar == 48)
            jjCheckNAdd(34);
         break;

      case 34:
         if (curChar == 47)
            addState(35);
         break;

      case 35:
         if ((0x3fe000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 24);
            jjCheckNAdd(36);
         }
         break;

      case 36:
         if ((0x3ff000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 24);
            jjCheckNAdd(36);
         }
         break;

      case 37:
         if ((0x3fe000000000000L & mask) != 0L)
            jjCheckNAddTwoStates(38, 34);
         break;

      case 38:
         if ((0x3ff000000000000L & mask) != 0L)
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
         if ((0x3ff000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 25);
            jjCheckNAdd(41);
         }
         break;

      case 42:
         if ((0x3fe000000000000L & mask) != 0L)
            jjCheckNAddTwoStates(43, 40);
         break;

      case 43:
         if ((0x3ff000000000000L & mask) != 0L)
            jjCheckNAddTwoStates(43, 40);
         break;

      case 44:
         if (curChar == 48)
         {
            kind = lowerKind(kind, 23);
            jjCheckNAddStates(7, 9);
         }
         break;

      case 45:
         if ((0x3fe000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 23);
            jjCheckNAddStates(0, 6);
         }
         break;

      case 46:
         if (curChar == 35)
            jjAddStates(22, 24);
         break;

      case 48:
         if ((0x280000000000L & mask) != 0L)
            jjCheckNAdd(49);
         break;

      case 49:
         if ((0x3000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 20);
            jjCheckNAdd(49);
         }
         break;

      case 51:
         if ((0x280000000000L & mask) != 0L)
            jjCheckNAdd(52);
         break;

      case 52:
         if ((0x3ff000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 21);
            jjCheckNAdd(52);
         }
         break;

      case 54:
         if ((0x280000000000L & mask) != 0L)
            jjCheckNAdd(55);
         break;

      case 55:
         if ((0xff000000000000L & mask) != 0L)
         {
            kind = lowerKind(kind, 22);
            jjCheckNAdd(55);
         }
         break;

      default:
         break;
   }

   return kind;
}

private int processLowAsciiInitialState(long mask, int kind)
{
   if ((0x7000ecca00000000L & mask) != 0L)
   {
      kind = lowerKind(kind, 28);
      jjCheckNAdd(10);
   }
   else if ((0x3fe000000000000L & mask) != 0L)
   {
      kind = lowerKind(kind, 23);
      jjCheckNAddStates(0, 6);
   }
   else if (curChar == 48)
   {
      kind = lowerKind(kind, 23);
      jjCheckNAddStates(7, 9);
   }
   else if (curChar == 34)
   {
      jjCheckNAddStates(10, 12);
   }
   else if (curChar == 59)
   {
      jjCheckNAddTwoStates(1, 2);
   }
   else if (curChar == 63)
   {
      addState(12);
   }

   if ((0x280000000000L & mask) != 0L)
      jjAddStates(13, 21);
   else if (curChar == 35)
      jjAddStates(22, 24);

   return kind;
}

private int processHighAsciiState(int state, long mask, int kind)
{
   switch (state)
   {
      case 0:
         if ((0x17fffffe07fffffeL & mask) != 0L)
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }

         if (curChar == 78)
            addState(7);
         else if (curChar == 73)
            addState(4);
         break;

      case 56:
         if ((0xffffffffefffffffL & mask) != 0L)
            jjCheckNAddStates(10, 12);
         else if (curChar == 92)
            addState(16);
         break;

      case 1:
         jjAddStates(27, 28);
         break;

      case 3:
         if (curChar == 73)
            addState(4);
         break;

      case 4:
         if (curChar == 78)
            addState(5);
         break;

      case 5:
         if (curChar == 70)
            kind = lowerKind(kind, 26);
         break;

      case 6:
         if (curChar == 78)
            addState(7);
         break;

      case 7:
         if (curChar == 97)
            addState(8);
         break;

      case 8:
         if (curChar == 78)
            kind = lowerKind(kind, 27);
         break;

      case 9:
         if ((0x17fffffe07fffffeL & mask) != 0L)
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }
         break;

      case 10:
         if ((0x17fffffe87fffffeL & mask) != 0L)
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }
         break;

      case 12:
         if ((0x7fffffe07fffffeL & mask) != 0L)
         {
            kind = lowerKind(kind, 29);
            jjCheckNAdd(13);
         }
         break;

      case 13:
         if ((0x7fffffe87fffffeL & mask) != 0L)
         {
            kind = lowerKind(kind, 29);
            jjCheckNAdd(13);
         }
         break;

      case 15:
         if (curChar == 92)
            addState(16);
         break;

      case 16:
         jjCheckNAddStates(10, 12);
         break;

      case 17:
         if ((0xffffffffefffffffL & mask) != 0L)
            jjCheckNAddStates(10, 12);
         break;

      case 23:
         if ((0x2000000020L & mask) != 0L)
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
         if ((0x7e0000007eL & mask) != 0L)
         {
            kind = lowerKind(kind, 21);
            jjCheckNAdd(52);
         }
         break;

      case 53:
         if (curChar == 111)
            jjAddStates(34, 35);
         break;

      default:
         break;
   }

   return kind;
}

private int processUnicodeState(int state, int kind)
{
   int vectorIndex = (curChar & 0xff) >> 6;
   long mask = 1L << (curChar & 077);

   if ((jjbitVec0[vectorIndex] & mask) == 0L)
      return kind;

   switch (state)
   {
      case 56:
      case 17:
      case 16:
         jjCheckNAddStates(10, 12);
         break;

      case 1:
         jjAddStates(27, 28);
         break;

      default:
         break;
   }

   return kind;
}

private int lowerKind(int currentKind, int candidateKind)
{
   return currentKind > candidateKind ? candidateKind : currentKind;
}

private void addState(int state)
{
   jjstateSet[jjnewStateCnt++] = state;
}