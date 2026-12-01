public static FunctionRegistry createDefaultRegistry(Container C) {
    FunctionRegistry fReg = new FunctionRegistry();
    Evaluator eval = new Evaluator(fReg, C);

    registerEvaluationFunctions(fReg, eval);
    registerCoreFunctions(fReg, eval);
    registerCollectionFunctions(fReg);
    registerSymbolicFunctions(fReg);
    registerComparisonFunctions(fReg);
    registerAccessFunctions(fReg);
    registerNumericalFunctions(fReg);
    registerStringFunctions(fReg);
    registerTypeFunctions(fReg);
    
    fReg.loadContainerDefintions(C);
    fReg.loadContainerInterfaces(C);
    
    return fReg;
}

private static void registerEvaluationFunctions(FunctionRegistry fReg, Evaluator eval) {
    fReg.addFunction(Uri.EVAL, eval);
    fReg.addFunction(Uri.EVAL_REF, new ReferenceEvalFunction(eval));
    fReg.addFunction(Uri.EVAL_ALL_REFS, new EvalAllRefsFunction(eval));
    fReg.addFunction(Uri.INIT_FUNCTION, new FunctionInitializer(fReg));
    fReg.addFunction(Uri.CONFIG_FUNCTION, new FunctionConfigurator(fReg));
    fReg.addFunction(Uri.LOAD_JAVA, new JavaFunctionLoader(fReg));
    fReg.addFunction(Uri.LOAD_JAVA_FACT, new JavaFunctionFactoryLoader(fReg));
    fReg.addFunction(Uri.CORE_LANG, new CoreLang());
    fReg.addFunction(Uri.CALL, new CallFunction());
    fReg.addFunction(Uri.LAMBDA, new LambdaFunctionEvaluator(fReg));
}

private static void registerCoreFunctions(FunctionRegistry fReg, Evaluator eval) {
    fReg.addFunction(Uri.FORALL, new EvalForall(eval));
    fReg.addFunction(Uri.EXISTS, new EvalExists(eval));
    fReg.addFunction(Uri.LET, new LetFunction(eval));
    fReg.addFunction(Uri.TYPE, new TypeCheckFunction(fReg));
    fReg.addFunction(Uri.ZIP, new ZipFunction(eval));
    fReg.addFunction(Uri.MAP, new MapFunction(eval));
    fReg.addFunction(Uri.FILTER, new FilterFunction(eval));
    fReg.addFunction(Uri.REDUCE, new ReduceFunction(eval));
    fReg.addFunction(Uri.MATCH, new MatchFunction(eval));
    fReg.addFunction(Uri.IF, new IfFunction(eval));
    fReg.addFunction(Uri.COND, new ConditionalFunction(eval));
    fReg.addFunction(Uri.AND, new EvalAnd(eval));
    fReg.addFunction(Uri.OR, new EvalOr(eval));
    fReg.addFunction(Uri.DOMAIN, new DomainExpansionFunction(eval));
    fReg.addFunction(Uri.QUOTE, new QuoteFunction());
    fReg.addFunction(Uri.NOT, new NotFunction());
}

private static void registerCollectionFunctions(FunctionRegistry fReg) {
    fReg.addFunction(Uri.IN, new InFunction());
    fReg.addFunction(Uri.CONTAINS, new ContainsFunction());
    fReg.addFunction(Uri.CONTAINS_ALL, new ContainsAllFunction());
    fReg.addFunction(Uri.CONTAINS_ANY, new ContainsAnyFunction());
    fReg.addFunction(Uri.CONTAINS_MATCH, new ContainsMatchFunction());
    fReg.addFunction(Uri.CONTAINS_KEY, new ContainsKeyFunction());
    fReg.addFunction(Uri.IS_UNIQUE_MAP, new IsUniqueMapFunction());
    fReg.addFunction(Uri.PUT_ALL, new PutAllFunction());
    fReg.addFunction(Uri.ADD_COL, new AddToCollectionFunction());
    fReg.addFunction(Uri.ADD_COL_ALL, new AddAllToCollectionFunction());
    fReg.addFunction(Uri.REM_COL, new RemoveFromCollectionFunction());
    fReg.addFunction(Uri.REM_COL_ALL, new RemoveAllFromCollectionFunction());
    fReg.addFunction(Uri.UNION, new UnionFunction());
    fReg.addFunction(Uri.CONCAT, new ConcatFunction());
}

private static void registerSymbolicFunctions(FunctionRegistry fReg) {
    fReg.addFunction(Uri.SYM_CONCAT, new SymbolicConcatFunction());
    fReg.addFunction(Uri.SYM_SPLIT, new SymbolicSplitFunction());
}

private static void registerComparisonFunctions(FunctionRegistry fReg) {
    fReg.addFunction(Uri.MATCHES, new MatchesFunction());
    fReg.addFunction(Uri.EQUALS, new EqualsFunction());
    fReg.addFunction(Uri.NOT_EQUALS, new NotEqualsFunction());
    fReg.addFunction(Uri.SUBSTITUTE, new SubstitutionFunction());
}

private static void registerAccessFunctions(FunctionRegistry fReg) {
    fReg.addFunction(Uri.FIRST, new FirstFunction());
    fReg.addFunction(Uri.LAST, new LastFunction());
    fReg.addFunction(Uri.KEY, new KeyFunction());
    fReg.addFunction(Uri.VALUE, new ValueFunction());
    fReg.addFunction(Uri.GET_IDX, new AtIndexFunction());
    fReg.addFunction(Uri.GET_KEY, new AtKeyFunction());
    fReg.addFunction(Uri.SIZE, new SizeOfFunction());
    fReg.addFunction(Uri.SUM, new SumFunction());
}

private static void registerNumericalFunctions(FunctionRegistry fReg) {
    fReg.addFunction(Uri.ADD, new AdditionFunction());
    fReg.addFunction(Uri.MULT, new MultiplyFunction());
    fReg.addFunction(Uri.SUB, new SubtractFunction());
    fReg.addFunction(Uri.DIV, new DivideFunction());
    fReg.addFunction(Uri.MODULO, new ModuloFunction());
    fReg.addFunction(Uri.GREATER_THAN, new GreaterThanFunction());
    fReg.addFunction(Uri.GREATER_THAN_EQ, new GreaterOrEqualsFunction());
    fReg.addFunction(Uri.LESS_THAN, new LessThanFunction());
    fReg.addFunction(Uri.LESS_THAN_EQ, new LessOrEqualsFunction());
    fReg.addFunction(Uri.IS_POSITIVE, (x) -> Term.bool(x.asNum().isPositive()));
    fReg.addFunction(Uri.IS_ZERO, (x) -> Term.bool(x.asNum().isZero()));
    fReg.addFunction(Uri.IS_NEGATIVE, (x) -> Term.bool(x.asNum().isNegative()));
    fReg.addFunction(Uri.IS_INF, (x) -> Term.bool(x.asNum().isInf()));
    fReg.addFunction(Uri.IS_INF_POS, (x) -> Term.bool(x.asNum().isInfPos()));
    fReg.addFunction(Uri.IS_INF_NEG, (x) -> Term.bool(x.asNum().isInfNeg()));
    fReg.addFunction(Uri.IS_NAN, (x) -> Term.bool(x.asNum().isNaN()));
}

private static void registerStringFunctions(FunctionRegistry fReg) {
    fReg.addFunction(Uri.STR_CONCAT, new StringConcat());
    fReg.addFunction(Uri.STR_MOD_NAME, new ModuleFolder());
}

private static void registerTypeFunctions(FunctionRegistry fReg) {
    fReg.addFunction(Uri.TYPE_TERM, new TermTypeFunction());
    fReg.addFunction(Uri.TYPE_NUMERICAL, new NumericalTypeFunction());
    fReg.addFunction(Uri.TYPE_INTEGER, new IntegerTypeFunction());
    fReg.addFunction(Uri.TYPE_RATIONAL, new RationalTypeFunction());
    fReg.addFunction(Uri.TYPE_REAL, new RealTypeFunction());
    fReg.addFunction(Uri.TYPE_INF, new InfinityTypeFunction());
    fReg.addFunction(Uri.TYPE_SYMBOLIC, new SymbolicTypeFunction());
    fReg.addFunction(Uri.TYPE_BOOLEAN, new BooleanTypeFunction());
    fReg.addFunction(Uri.TYPE_STRING, new StringTypeFunction());
    fReg.addFunction(Uri.TYPE_VARIABLE, new VariableTypeFunction());
    fReg.addFunction(Uri.TYPE_EREF, new ReferenceTypeFunction());
    fReg.addFunction(Uri.TYPE_FREF, new FunctionReferenceTypeFunction());
    fReg.addFunction(Uri.TYPE_COLLECTION, new CollectionTypeFunction());
    fReg.addFunction(Uri.TYPE_LIST, new ListTypeFunction());
    fReg.addFunction(Uri.TYPE_SET, new SetTypeFunction());
    fReg.addFunction(Uri.TYPE_TUPLE, new TupleTypeFunction());
    fReg.addFunction(Uri.TYPE_KEY_VALUE, new KeyValueTypeFunction());
}