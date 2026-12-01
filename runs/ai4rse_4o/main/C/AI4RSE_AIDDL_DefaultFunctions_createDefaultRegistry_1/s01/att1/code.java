public static FunctionRegistry createDefaultRegistry(Container container) {
    FunctionRegistry functionRegistry = new FunctionRegistry();
    Evaluator evaluator = new Evaluator(functionRegistry, container);

    // Core evaluation functions
    registerCoreFunctions(functionRegistry, evaluator);

    // Higher-order functions
    registerHigherOrderFunctions(functionRegistry, evaluator);

    // Logical functions
    registerLogicalFunctions(functionRegistry, evaluator);

    // Collection functions
    registerCollectionFunctions(functionRegistry);

    // Symbolic and string functions
    registerSymbolicAndStringFunctions(functionRegistry);

    // Numerical functions
    registerNumericalFunctions(functionRegistry);

    // Type-checking functions
    registerTypeFunctions(functionRegistry);

    // Load container definitions and interfaces
    functionRegistry.loadContainerDefintions(container);
    functionRegistry.loadContainerInterfaces(container);

    return functionRegistry;
}

private static void registerCoreFunctions(FunctionRegistry functionRegistry, Evaluator evaluator) {
    functionRegistry.addFunction(Uri.EVAL, evaluator);
    functionRegistry.addFunction(Uri.EVAL_REF, new ReferenceEvalFunction(evaluator));
    functionRegistry.addFunction(Uri.EVAL_ALL_REFS, new EvalAllRefsFunction(evaluator));
    functionRegistry.addFunction(Uri.INIT_FUNCTION, new FunctionInitializer(functionRegistry));
    functionRegistry.addFunction(Uri.CONFIG_FUNCTION, new FunctionConfigurator(functionRegistry));
    functionRegistry.addFunction(Uri.LOAD_JAVA, new JavaFunctionLoader(functionRegistry));
    functionRegistry.addFunction(Uri.LOAD_JAVA_FACT, new JavaFunctionFactoryLoader(functionRegistry));
    functionRegistry.addFunction(Uri.CORE_LANG, new CoreLang());
    functionRegistry.addFunction(Uri.CALL, new CallFunction());
    functionRegistry.addFunction(Uri.LAMBDA, new LambdaFunctionEvaluator(functionRegistry));
}

private static void registerHigherOrderFunctions(FunctionRegistry functionRegistry, Evaluator evaluator) {
    functionRegistry.addFunction(Uri.FORALL, new EvalForall(evaluator));
    functionRegistry.addFunction(Uri.EXISTS, new EvalExists(evaluator));
    functionRegistry.addFunction(Uri.LET, new LetFunction(evaluator));
    functionRegistry.addFunction(Uri.TYPE, new TypeCheckFunction(functionRegistry));
    functionRegistry.addFunction(Uri.ZIP, new ZipFunction(evaluator));
    functionRegistry.addFunction(Uri.MAP, new MapFunction(evaluator));
    functionRegistry.addFunction(Uri.FILTER, new FilterFunction(evaluator));
    functionRegistry.addFunction(Uri.REDUCE, new ReduceFunction(evaluator));
    functionRegistry.addFunction(Uri.MATCH, new MatchFunction(evaluator));
    functionRegistry.addFunction(Uri.IF, new IfFunction(evaluator));
    functionRegistry.addFunction(Uri.COND, new ConditionalFunction(evaluator));
}

private static void registerLogicalFunctions(FunctionRegistry functionRegistry, Evaluator evaluator) {
    functionRegistry.addFunction(Uri.AND, new EvalAnd(evaluator));
    functionRegistry.addFunction(Uri.OR, new EvalOr(evaluator));
    functionRegistry.addFunction(Uri.NOT, new NotFunction());
    functionRegistry.addFunction(Uri.DOMAIN, new DomainExpansionFunction(evaluator));
}

private static void registerCollectionFunctions(FunctionRegistry functionRegistry) {
    functionRegistry.addFunction(Uri.IN, new InFunction());
    functionRegistry.addFunction(Uri.CONTAINS, new ContainsFunction());
    functionRegistry.addFunction(Uri.CONTAINS_ALL, new ContainsAllFunction());
    functionRegistry.addFunction(Uri.CONTAINS_ANY, new ContainsAnyFunction());
    functionRegistry.addFunction(Uri.CONTAINS_MATCH, new ContainsMatchFunction());
    functionRegistry.addFunction(Uri.CONTAINS_KEY, new ContainsKeyFunction());
    functionRegistry.addFunction(Uri.IS_UNIQUE_MAP, new IsUniqueMapFunction());
    functionRegistry.addFunction(Uri.PUT_ALL, new PutAllFunction());
    functionRegistry.addFunction(Uri.ADD_COL, new AddToCollectionFunction());
    functionRegistry.addFunction(Uri.ADD_COL_ALL, new AddAllToCollectionFunction());
    functionRegistry.addFunction(Uri.REM_COL, new RemoveFromCollectionFunction());
    functionRegistry.addFunction(Uri.REM_COL_ALL, new RemoveAllFromCollectionFunction());
    functionRegistry.addFunction(Uri.UNION, new UnionFunction());
    functionRegistry.addFunction(Uri.CONCAT, new ConcatFunction());
    functionRegistry.addFunction(Uri.FIRST, new FirstFunction());
    functionRegistry.addFunction(Uri.LAST, new LastFunction());
    functionRegistry.addFunction(Uri.KEY, new KeyFunction());
    functionRegistry.addFunction(Uri.VALUE, new ValueFunction());
    functionRegistry.addFunction(Uri.GET_IDX, new AtIndexFunction());
    functionRegistry.addFunction(Uri.GET_KEY, new AtKeyFunction());
    functionRegistry.addFunction(Uri.SIZE, new SizeOfFunction());
    functionRegistry.addFunction(Uri.SUM, new SumFunction());
}

private static void registerSymbolicAndStringFunctions(FunctionRegistry functionRegistry) {
    functionRegistry.addFunction(Uri.SYM_CONCAT, new SymbolicConcatFunction());
    functionRegistry.addFunction(Uri.SYM_SPLIT, new SymbolicSplitFunction());
    functionRegistry.addFunction(Uri.MATCHES, new MatchesFunction());
    functionRegistry.addFunction(Uri.EQUALS, new EqualsFunction());
    functionRegistry.addFunction(Uri.NOT_EQUALS, new NotEqualsFunction());
    functionRegistry.addFunction(Uri.SUBSTITUTE, new SubstitutionFunction());
    functionRegistry.addFunction(Uri.QUOTE, new QuoteFunction());
    functionRegistry.addFunction(Uri.STR_CONCAT, new StringConcat());
    functionRegistry.addFunction(Uri.STR_MOD_NAME, new ModuleFolder());
}

private static void registerNumericalFunctions(FunctionRegistry functionRegistry) {
    functionRegistry.addFunction(Uri.ADD, new AdditionFunction());
    functionRegistry.addFunction(Uri.MULT, new MultiplyFunction());
    functionRegistry.addFunction(Uri.SUB, new SubtractFunction());
    functionRegistry.addFunction(Uri.DIV, new DivideFunction());
    functionRegistry.addFunction(Uri.MODULO, new ModuloFunction());
    functionRegistry.addFunction(Uri.GREATER_THAN, new GreaterThanFunction());
    functionRegistry.addFunction(Uri.GREATER_THAN_EQ, new GreaterOrEqualsFunction());
    functionRegistry.addFunction(Uri.LESS_THAN, new LessThanFunction());
    functionRegistry.addFunction(Uri.LESS_THAN_EQ, new LessOrEqualsFunction());
    functionRegistry.addFunction(Uri.IS_POSITIVE, x -> Term.bool(x.asNum().isPositive()));
    functionRegistry.addFunction(Uri.IS_ZERO, x -> Term.bool(x.asNum().isZero()));
    functionRegistry.addFunction(Uri.IS_NEGATIVE, x -> Term.bool(x.asNum().isNegative()));
    functionRegistry.addFunction(Uri.IS_INF, x -> Term.bool(x.asNum().isInf()));
    functionRegistry.addFunction(Uri.IS_INF_POS, x -> Term.bool(x.asNum().isInfPos()));
    functionRegistry.addFunction(Uri.IS_INF_NEG, x -> Term.bool(x.asNum().isInfNeg()));
    functionRegistry.addFunction(Uri.IS_NAN, x -> Term.bool(x.asNum().isNaN()));
}

private static void registerTypeFunctions(FunctionRegistry functionRegistry) {
    functionRegistry.addFunction(Uri.TYPE_TERM, new TermTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_NUMERICAL, new NumericalTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_INTEGER, new IntegerTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_RATIONAL, new RationalTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_REAL, new RealTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_INF, new InfinityTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_SYMBOLIC, new SymbolicTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_BOOLEAN, new BooleanTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_STRING, new StringTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_VARIABLE, new VariableTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_EREF, new ReferenceTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_FREF, new FunctionReferenceTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_COLLECTION, new CollectionTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_LIST, new ListTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_SET, new SetTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_TUPLE, new TupleTypeFunction());
    functionRegistry.addFunction(Uri.TYPE_KEY_VALUE, new KeyValueTypeFunction());
}