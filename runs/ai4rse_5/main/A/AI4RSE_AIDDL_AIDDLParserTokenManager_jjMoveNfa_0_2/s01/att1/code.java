private static final int NO_KIND = Integer.MAX_VALUE;
private static final int STATE_COUNT = 56;

private int jjMoveNfa_0(int startState, int curPos)
{
   int startsAt = 0;
   int stateCount = 1;
   int kind = NO_KIND;

   jjnewStateCnt = STATE_COUNT;
   jjstateSet[0] = startState;

   for (;;)
   {
      advanceRound();

      if (curChar < 64)
         kind = processLowAsciiStates(stateCount, startsAt, kind);
      else if (curChar < 128)
         kind = processHighAsciiStates(stateCount, startsAt, kind);
      else
         processUnicodeStates(stateCount, startsAt);

      if (kind != NO_KIND)
      {
         jjmatchedKind = kind;
         jjmatchedPos = curPos;
         kind = NO_KIND;
      }

      ++curPos;
      stateCount = jjnewStateCnt;
      jjnewStateCnt = startsAt;
      startsAt = STATE_COUNT - startsAt;

      if (stateCount == startsAt)
         return curPos;

      try
      {
         curChar = input_stream.readChar();
      }
      catch (java.io.IOException ignored)
      {
         return curPos;
      }
   }
}

private void advanceRound()
{
   if (++jjround == Integer.MAX_VALUE)
      ReInitRounds();
}

private int processLowAsciiStates(int stateCount, int startsAt, int kind)
{
   long mask = 1L << curChar;

   while (stateCount != startsAt)
      kind = processLowAsciiState(jjstateSet[--stateCount], mask, kind);

   return kind;
}

private int processLowAsciiState(int state, long mask, int kind)
{
   switch (state)
   {
      case 0:
         return processLowAsciiInitialState(mask, kind);

      case 56:
         if (matches(mask, 0xfffffffbffffffffL))
            jjCheckNAddStates(10, 12);
         else if (curChar == 34)
            kind = lowerKind(kind, 30);
         return kind;

      case 1:
         if (matches(mask, 0xfffffffffffffbffL))
            jjCheckNAddTwoStates(1, 2);
         return kind;

      case 2:
         return curChar == 10 ? lowerKind(kind, 1) : kind;

      case 9:
         if (matches(mask, 0x7000ecca00000000L))
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }
         return kind;

      case 10:
         if (matches(mask, 0x73ff6cca00000000L))
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }
         return kind;

      case 11:
         addStateIfCharacter(63, 12);
         return kind;

      case 13:
         if (matches(mask, 0x3ff608000000000L))
         {
            kind = lowerKind(kind, 29);
            addState(13);
         }
         return kind;

      case 14:
         if (curChar == 34)
            jjCheckNAddStates(10, 12);
         return kind;

      case 16:
         jjCheckNAddStates(10, 12);
         return kind;

      case 17:
         if (matches(mask, 0xfffffffbffffffffL))
            jjCheckNAddStates(10, 12);
         return kind;

      case 18:
         return curChar == 34 ? lowerKind(kind, 30) : kind;

      case 19:
         if (matches(mask, 0x280000000000L))
            jjAddStates(13, 21);
         return kind;

      case 20:
         if (curChar == 48)
            jjCheckNAdd(21);
         return kind;

      case 21:
         if (curChar == 46)
            jjCheckNAdd(22);
         return kind;

      case 22:
         if (matches(mask, 0x3ff000000000000L))
            jjCheckNAddTwoStates(22, 23);
         return kind;

      case 24:
         if (matches(mask, 0x280000000000L))
            jjAddStates(25, 26);
         return kind;

      case 25:
         return curChar == 48 ? lowerKind(kind, 19) : kind;

      case 26:
         if (matches(mask, 0x3fe000000000000L))
         {
            kind = lowerKind(kind, 19);
            jjCheckNAdd(27);
         }
         return kind;

      case 27:
         if (matches(mask, 0x3ff000000000000L))
         {
            kind = lowerKind(kind, 19);
            jjCheckNAdd(27);
         }
         return kind;

      case 28:
         if (matches(mask, 0x3fe000000000000L))
            jjCheckNAddTwoStates(29, 21);
         return kind;

      case 29:
         if (matches(mask, 0x3ff000000000000L))
            jjCheckNAddTwoStates(29, 21);
         return kind;

      case 30:
         return curChar == 48 ? lowerKind(kind, 23) : kind;

      case 31:
         if (matches(mask, 0x3fe000000000000L))
         {
            kind = lowerKind(kind, 23);
            jjCheckNAdd(32);
         }
         return kind;

      case 32:
         if (matches(mask, 0x3ff000000000000L))
         {
            kind = lowerKind(kind, 23);
            jjCheckNAdd(32);
         }
         return kind;

      case 33:
         if (curChar == 48)
            jjCheckNAdd(34);
         return kind;

      case 34:
         addStateIfCharacter(47, 35);
         return kind;

      case 35:
         if (matches(mask, 0x3fe000000000000L))
         {
            kind = lowerKind(kind, 24);
            jjCheckNAdd(36);
         }
         return kind;

      case 36:
         if (matches(mask, 0x3ff000000000000L))
         {
            kind = lowerKind(kind, 24);
            jjCheckNAdd(36);
         }
         return kind;

      case 37:
         if (matches(mask, 0x3fe000000000000L))
            jjCheckNAddTwoStates(38, 34);
         return kind;

      case 38:
         if (matches(mask, 0x3ff000000000000L))
            jjCheckNAddTwoStates(38, 34);
         return kind;

      case 39:
         if (curChar == 48)
            jjCheckNAdd(40);
         return kind;

      case 40:
         if (curChar == 46)
            jjCheckNAdd(41);
         return kind;

      case 41:
         if (matches(mask, 0x3ff000000000000L))
         {
            kind = lowerKind(kind, 25);
            jjCheckNAdd(41);
         }
         return kind;

      case 42:
         if (matches(mask, 0x3fe000000000000L))
            jjCheckNAddTwoStates(43, 40);
         return kind;

      case 43:
         if (matches(mask, 0x3ff000000000000L))
            jjCheckNAddTwoStates(43, 40);
         return kind;

      case 44:
         if (curChar == 48)
         {
            kind = lowerKind(kind, 23);
            jjCheckNAddStates(7, 9);
         }
         return kind;

      case 45:
         if (matches(mask, 0x3fe000000000000L))
         {
            kind = lowerKind(kind, 23);
            jjCheckNAddStates(0, 6);
         }
         return kind;

      case 46:
         if (curChar == 35)
            jjAddStates(22, 24);
         return kind;

      case 48:
         if (matches(mask, 0x280000000000L))
            jjCheckNAdd(49);
         return kind;

      case 49:
         if (matches(mask, 0x3000000000000L))
         {
            kind = lowerKind(kind, 20);
            jjCheckNAdd(49);
         }
         return kind;

      case 51:
         if (matches(mask, 0x280000000000L))
            jjCheckNAdd(52);
         return kind;

      case 52:
         if (matches(mask, 0x3ff000000000000L))
         {
            kind = lowerKind(kind, 21);
            jjCheckNAdd(52);
         }
         return kind;

      case 54:
         if (matches(mask, 0x280000000000L))
            jjCheckNAdd(55);
         return kind;

      case 55:
         if (matches(mask, 0xff000000000000L))
         {
            kind = lowerKind(kind, 22);
            jjCheckNAdd(55);
         }
         return kind;

      default:
         return kind;
   }
}

private int processLowAsciiInitialState(long mask, int kind)
{
   if (matches(mask, 0x7000ecca00000000L))
   {
      kind = lowerKind(kind, 28);
      jjCheckNAdd(10);
   }
   else if (matches(mask, 0x3fe000000000000L))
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

   if (matches(mask, 0x280000000000L))
      jjAddStates(13, 21);
   else if (curChar == 35)
      jjAddStates(22, 24);

   return kind;
}

private int processHighAsciiStates(int stateCount, int startsAt, int kind)
{
   long mask = 1L << (curChar & 077);

   while (stateCount != startsAt)
      kind = processHighAsciiState(jjstateSet[--stateCount], mask, kind);

   return kind;
}

private int processHighAsciiState(int state, long mask, int kind)
{
   switch (state)
   {
      case 0:
         if (matches(mask, 0x17fffffe07fffffeL))
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }

         if (curChar == 78)
            addState(7);
         else if (curChar == 73)
            addState(4);
         return kind;

      case 56:
         if (matches(mask, 0xffffffffefffffffL))
            jjCheckNAddStates(10, 12);
         else if (curChar == 92)
            addState(16);
         return kind;

      case 1:
         jjAddStates(27, 28);
         return kind;

      case 3:
         addStateIfCharacter(73, 4);
         return kind;

      case 4:
         addStateIfCharacter(78, 5);
         return kind;

      case 5:
         return curChar == 70 ? lowerKind(kind, 26) : kind;

      case 6:
         addStateIfCharacter(78, 7);
         return kind;

      case 7:
         addStateIfCharacter(97, 8);
         return kind;

      case 8:
         return curChar == 78 ? lowerKind(kind, 27) : kind;

      case 9:
         if (matches(mask, 0x17fffffe07fffffeL))
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }
         return kind;

      case 10:
         if (matches(mask, 0x17fffffe87fffffeL))
         {
            kind = lowerKind(kind, 28);
            jjCheckNAdd(10);
         }
         return kind;

      case 12:
         if (matches(mask, 0x7fffffe07fffffeL))
         {
            kind = lowerKind(kind, 29);
            jjCheckNAdd(13);
         }
         return kind;

      case 13:
         if (matches(mask, 0x7fffffe87fffffeL))
         {
            kind = lowerKind(kind, 29);
            jjCheckNAdd(13);
         }
         return kind;

      case 15:
         addStateIfCharacter(92, 16);
         return kind;

      case 16:
         jjCheckNAddStates(10, 12);
         return kind;

      case 17:
         if (matches(mask, 0xffffffffefffffffL))
            jjCheckNAddStates(10, 12);
         return kind;

      case 23:
         if (matches(mask, 0x2000000020L))
            jjAddStates(29, 31);
         return kind;

      case 47:
         if (curChar == 98)
            jjAddStates(32, 33);
         return kind;

      case 50:
         if (curChar == 120)
            jjCheckNAddTwoStates(51, 52);
         return kind;

      case 52:
         if (matches(mask, 0x7e0000007eL))
         {
            kind = lowerKind(kind, 21);
            jjCheckNAdd(52);
         }
         return kind;

      case 53:
         if (curChar == 111)
            jjAddStates(34, 35);
         return kind;

      default:
         return kind;
   }
}

private void processUnicodeStates(int stateCount, int startsAt)
{
   int vectorIndex = (curChar & 0xff) >> 6;
   long mask = 1L << (curChar & 077);

   while (stateCount != startsAt)
      processUnicodeState(jjstateSet[--stateCount], vectorIndex, mask);
}

private void processUnicodeState(int state, int vectorIndex, long mask)
{
   switch (state)
   {
      case 56:
      case 17:
      case 16:
         if ((jjbitVec0[vectorIndex] & mask) != 0L)
            jjCheckNAddStates(10, 12);
         break;

      case 1:
         if ((jjbitVec0[vectorIndex] & mask) != 0L)
            jjAddStates(27, 28);
         break;

      default:
         break;
   }
}

private boolean matches(long characterMask, long acceptedCharacters)
{
   return (acceptedCharacters & characterMask) != 0L;
}

private int lowerKind(int currentKind, int candidateKind)
{
   return Math.min(currentKind, candidateKind);
}

private void addState(int state)
{
   jjstateSet[jjnewStateCnt++] = state;
}

private void addStateIfCharacter(int expectedCharacter, int state)
{
   if (curChar == expectedCharacter)
      addState(state);
}