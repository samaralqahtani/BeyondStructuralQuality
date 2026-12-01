private int jjMoveNfa_0(int startState, int curPos)
{
   int startsAt = 0;
   int i = 1;
   int kind = Integer.MAX_VALUE;

   jjnewStateCnt = 56;
   jjstateSet[0] = startState;

   for (;;)
   {
      if (++jjround == Integer.MAX_VALUE)
         ReInitRounds();

      if (curChar < 64)
      {
         long charMask = 1L << curChar;
         do
         {
            kind = jjProcessLowCharState(jjstateSet[--i], charMask, kind);
         } while (i != startsAt);
      }
      else if (curChar < 128)
      {
         long charMask = 1L << (curChar & 077);
         do
         {
            kind = jjProcessAsciiState(jjstateSet[--i], charMask, kind);
         } while (i != startsAt);
      }
      else
      {
         int vectorIndex = (curChar & 0xff) >> 6;
         long charMask = 1L << (curChar & 077);
         do
         {
            jjProcessUnicodeState(jjstateSet[--i], vectorIndex, charMask);
         } while (i != startsAt);
      }

      if (kind != Integer.MAX_VALUE)
      {
         jjmatchedKind = kind;
         jjmatchedPos = curPos;
         kind = Integer.MAX_VALUE;
      }

      ++curPos;
      i = jjnewStateCnt;
      startsAt = 56 - (jjnewStateCnt = startsAt);
      if (i == startsAt)
         return curPos;

      try
      {
         curChar = input_stream.readChar();
      }
      catch (java.io.IOException e)
      {
         return curPos;
      }
   }
}

private int jjProcessLowCharState(int state, long charMask, int kind)
{
   if (state == 56 || state <= 18)
      return jjProcessLowCharState0To18(state, charMask, kind);
   if (state <= 38)
      return jjProcessLowCharState19To38(state, charMask, kind);
   return jjProcessLowCharState39To55(state, charMask, kind);
}

private int jjProcessLowCharState0To18(int state, long charMask, int kind)
{
   switch (state)
   {
      case 0:
         if ((0x7000ecca00000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 28);
            jjCheckNAdd(10);
         }
         else if ((0x3fe000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 23);
            jjCheckNAddStates(0, 6);
         }
         else if (curChar == 48)
         {
            kind = Math.min(kind, 23);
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
            jjstateSet[jjnewStateCnt++] = 12;
         }

         if ((0x280000000000L & charMask) != 0L)
            jjAddStates(13, 21);
         else if (curChar == 35)
            jjAddStates(22, 24);
         break;

      case 56:
         if ((0xfffffffbffffffffL & charMask) != 0L)
            jjCheckNAddStates(10, 12);
         else if (curChar == 34)
            kind = Math.min(kind, 30);
         break;

      case 1:
         if ((0xfffffffffffffbffL & charMask) != 0L)
            jjCheckNAddTwoStates(1, 2);
         break;

      case 2:
         if (curChar == 10)
            kind = Math.min(kind, 1);
         break;

      case 9:
         if ((0x7000ecca00000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 28);
            jjCheckNAdd(10);
         }
         break;

      case 10:
         if ((0x73ff6cca00000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 28);
            jjCheckNAdd(10);
         }
         break;

      case 11:
         if (curChar == 63)
            jjstateSet[jjnewStateCnt++] = 12;
         break;

      case 13:
         if ((0x3ff608000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 29);
            jjstateSet[jjnewStateCnt++] = 13;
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
         if ((0xfffffffbffffffffL & charMask) != 0L)
            jjCheckNAddStates(10, 12);
         break;

      case 18:
         if (curChar == 34)
            kind = Math.min(kind, 30);
         break;

      default:
         break;
   }
   return kind;
}

private int jjProcessLowCharState19To38(int state, long charMask, int kind)
{
   switch (state)
   {
      case 19:
         if ((0x280000000000L & charMask) != 0L)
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
         if ((0x3ff000000000000L & charMask) != 0L)
            jjCheckNAddTwoStates(22, 23);
         break;

      case 24:
         if ((0x280000000000L & charMask) != 0L)
            jjAddStates(25, 26);
         break;

      case 25:
         if (curChar == 48)
            kind = Math.min(kind, 19);
         break;

      case 26:
         if ((0x3fe000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 19);
            jjCheckNAdd(27);
         }
         break;

      case 27:
         if ((0x3ff000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 19);
            jjCheckNAdd(27);
         }
         break;

      case 28:
         if ((0x3fe000000000000L & charMask) != 0L)
            jjCheckNAddTwoStates(29, 21);
         break;

      case 29:
         if ((0x3ff000000000000L & charMask) != 0L)
            jjCheckNAddTwoStates(29, 21);
         break;

      case 30:
         if (curChar == 48)
            kind = Math.min(kind, 23);
         break;

      case 31:
         if ((0x3fe000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 23);
            jjCheckNAdd(32);
         }
         break;

      case 32:
         if ((0x3ff000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 23);
            jjCheckNAdd(32);
         }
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
         if ((0x3fe000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 24);
            jjCheckNAdd(36);
         }
         break;

      case 36:
         if ((0x3ff000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 24);
            jjCheckNAdd(36);
         }
         break;

      case 37:
         if ((0x3fe000000000000L & charMask) != 0L)
            jjCheckNAddTwoStates(38, 34);
         break;

      case 38:
         if ((0x3ff000000000000L & charMask) != 0L)
            jjCheckNAddTwoStates(38, 34);
         break;

      default:
         break;
   }
   return kind;
}

private int jjProcessLowCharState39To55(int state, long charMask, int kind)
{
   switch (state)
   {
      case 39:
         if (curChar == 48)
            jjCheckNAdd(40);
         break;

      case 40:
         if (curChar == 46)
            jjCheckNAdd(41);
         break;

      case 41:
         if ((0x3ff000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 25);
            jjCheckNAdd(41);
         }
         break;

      case 42:
         if ((0x3fe000000000000L & charMask) != 0L)
            jjCheckNAddTwoStates(43, 40);
         break;

      case 43:
         if ((0x3ff000000000000L & charMask) != 0L)
            jjCheckNAddTwoStates(43, 40);
         break;

      case 44:
         if (curChar == 48)
         {
            kind = Math.min(kind, 23);
            jjCheckNAddStates(7, 9);
         }
         break;

      case 45:
         if ((0x3fe000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 23);
            jjCheckNAddStates(0, 6);
         }
         break;

      case 46:
         if (curChar == 35)
            jjAddStates(22, 24);
         break;

      case 48:
         if ((0x280000000000L & charMask) != 0L)
            jjCheckNAdd(49);
         break;

      case 49:
         if ((0x3000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 20);
            jjCheckNAdd(49);
         }
         break;

      case 51:
         if ((0x280000000000L & charMask) != 0L)
            jjCheckNAdd(52);
         break;

      case 52:
         if ((0x3ff000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 21);
            jjCheckNAdd(52);
         }
         break;

      case 54:
         if ((0x280000000000L & charMask) != 0L)
            jjCheckNAdd(55);
         break;

      case 55:
         if ((0xff000000000000L & charMask) != 0L)
         {
            kind = Math.min(kind, 22);
            jjCheckNAdd(55);
         }
         break;

      default:
         break;
   }
   return kind;
}

private int jjProcessAsciiState(int state, long charMask, int kind)
{
   if (state == 56 || state <= 17)
      return jjProcessAsciiState0To17(state, charMask, kind);
   return jjProcessAsciiState23To53(state, charMask, kind);
}

private int jjProcessAsciiState0To17(int state, long charMask, int kind)
{
   switch (state)
   {
      case 0:
         if ((0x17fffffe07fffffeL & charMask) != 0L)
         {
            kind = Math.min(kind, 28);
            jjCheckNAdd(10);
         }

         if (curChar == 78)
            jjstateSet[jjnewStateCnt++] = 7;
         else if (curChar == 73)
            jjstateSet[jjnewStateCnt++] = 4;
         break;

      case 56:
         if ((0xffffffffefffffffL & charMask) != 0L)
            jjCheckNAddStates(10, 12);
         else if (curChar == 92)
            jjstateSet[jjnewStateCnt++] = 16;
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
         if (curChar == 70)
            kind = Math.min(kind, 26);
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
         if (curChar == 78)
            kind = Math.min(kind, 27);
         break;

      case 9:
         if ((0x17fffffe07fffffeL & charMask) != 0L)
         {
            kind = Math.min(kind, 28);
            jjCheckNAdd(10);
         }
         break;

      case 10:
         if ((0x17fffffe87fffffeL & charMask) != 0L)
         {
            kind = Math.min(kind, 28);
            jjCheckNAdd(10);
         }
         break;

      case 12:
         if ((0x7fffffe07fffffeL & charMask) != 0L)
         {
            kind = Math.min(kind, 29);
            jjCheckNAdd(13);
         }
         break;

      case 13:
         if ((0x7fffffe87fffffeL & charMask) != 0L)
         {
            kind = Math.min(kind, 29);
            jjCheckNAdd(13);
         }
         break;

      case 15:
         if (curChar == 92)
            jjstateSet[jjnewStateCnt++] = 16;
         break;

      case 16:
         jjCheckNAddStates(10, 12);
         break;

      case 17:
         if ((0xffffffffefffffffL & charMask) != 0L)
            jjCheckNAddStates(10, 12);
         break;

      default:
         break;
   }
   return kind;
}

private int jjProcessAsciiState23To53(int state, long charMask, int kind)
{
   switch (state)
   {
      case 23:
         if ((0x2000000020L & charMask) != 0L)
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
         if ((0x7e0000007eL & charMask) != 0L)
         {
            kind = Math.min(kind, 21);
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

private void jjProcessUnicodeState(int state, int vectorIndex, long charMask)
{
   switch (state)
   {
      case 56:
      case 17:
      case 16:
         if ((jjbitVec0[vectorIndex] & charMask) != 0L)
            jjCheckNAddStates(10, 12);
         break;

      case 1:
         if ((jjbitVec0[vectorIndex] & charMask) != 0L)
            jjAddStates(27, 28);
         break;

      default:
         break;
   }
}