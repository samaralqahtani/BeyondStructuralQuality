public static FunctionRegistry createDefaultRegistry(Container container) {
    FunctionRegistry registry = new FunctionRegistry();
    Evaluator evaluator = new Evaluator(registry, container);

    registerEvaluationFunctions(registry, evaluator);
    registerRegistryFunctions(registry);
    registerControlFlowFunctions(registry, evaluator);
    registerCollectionFunctions(registry);
    registerSymbolicFunctions(registry);
    registerAccessFunctions(registry);
    registerNumericalFunctions(registry);
    registerStringFunctions(registry);
    registerTypeFunctions(registry);

    registry.loadContainerDefintions(container);
    registry.loadContainerInterfaces(container);

    return registry;
}

private static void registerEvaluationFunctions(
        FunctionRegistry registry,
        Evaluator evaluator) {
    registry.addFunction(Uri.EVAL, evaluator);
    registry.addFunction(Uri.EVAL_REF, new ReferenceEvalFunction(evaluator));
    registry.addFunction(Uri.EVAL_ALL_REFS, new EvalAllRefsFunction(evaluator));
}

private static void registerRegistryFunctions(FunctionRegistry registry) {
    registry.addFunction(Uri.INIT_FUNCTION, new FunctionInitializer(registry));
    registry.addFunction(Uri.CONFIG_FUNCTION, new FunctionConfigurator(registry));
    registry.addFunction(Uri.LOAD_JAVA, new JavaFunctionLoader(registry));
    registry.addFunction(
            Uri.LOAD_JAVA_FACT,
            new JavaFunctionFactoryLoader(registry));

    registry.addFunction(Uri.CORE_LANG, new CoreLang());
    registry.addFunction(Uri.CALL, new CallFunction());
    registry.addFunction(Uri.LAMBDA, new LambdaFunctionEvaluator(registry));
    registry.addFunction(Uri.TYPE, new TypeCheckFunction(registry));
}

private static void registerControlFlowFunctions(
        FunctionRegistry registry,
        Evaluator evaluator) {
    registry.addFunction(Uri.FORALL, new EvalForall(evaluator));
    registry.addFunction(Uri.EXISTS, new EvalExists(evaluator));
    registry.addFunction(Uri.LET, new LetFunction(evaluator));
    registry.addFunction(Uri.ZIP, new ZipFunction(evaluator));
    registry.addFunction(Uri.MAP, new MapFunction(evaluator));
    registry.addFunction(Uri.FILTER, new FilterFunction(evaluator));
    registry.addFunction(Uri.REDUCE, new ReduceFunction(evaluator));
    registry.addFunction(Uri.MATCH, new MatchFunction(evaluator));
    registry.addFunction(Uri.IF, new IfFunction(evaluator));
    registry.addFunction(Uri.COND, new ConditionalFunction(evaluator));
    registry.addFunction(Uri.AND, new EvalAnd(evaluator));
    registry.addFunction(Uri.OR, new EvalOr(evaluator));
    registry.addFunction(Uri.DOMAIN, new DomainExpansionFunction(evaluator));

    registry.addFunction(Uri.QUOTE, new QuoteFunction());
    registry.addFunction(Uri.NOT, new NotFunction());
}

private static void registerCollectionFunctions(FunctionRegistry registry) {
    registry.addFunction(Uri.IN, new InFunction());
    registry.addFunction(Uri.CONTAINS, new ContainsFunction());
    registry.addFunction(Uri.CONTAINS_ALL, new ContainsAllFunction());
    registry.addFunction(Uri.CONTAINS_ANY, new ContainsAnyFunction());
    registry.addFunction(Uri.CONTAINS_MATCH, new ContainsMatchFunction());
    registry.addFunction(Uri.CONTAINS_KEY, new ContainsKeyFunction());
    registry.addFunction(Uri.IS_UNIQUE_MAP, new IsUniqueMapFunction());

    registry.addFunction(Uri.PUT_ALL, new PutAllFunction());
    registry.addFunction(Uri.ADD_COL, new AddToCollectionFunction());
    registry.addFunction(Uri.ADD_COL_ALL, new AddAllToCollectionFunction());
    registry.addFunction(Uri.REM_COL, new RemoveFromCollectionFunction());
    registry.addFunction(Uri.REM_COL_ALL, new RemoveAllFromCollectionFunction());
    registry.addFunction(Uri.UNION, new UnionFunction());
    registry.addFunction(Uri.CONCAT, new ConcatFunction());
}

private static void registerSymbolicFunctions(FunctionRegistry registry) {
    registry.addFunction(Uri.SYM_CONCAT, new SymbolicConcatFunction());
    registry.addFunction(Uri.SYM_SPLIT, new SymbolicSplitFunction());
    registry.addFunction(Uri.MATCHES, new MatchesFunction());
    registry.addFunction(Uri.EQUALS, new EqualsFunction());
    registry.addFunction(Uri.NOT_EQUALS, new NotEqualsFunction());
    registry.addFunction(Uri.SUBSTITUTE, new SubstitutionFunction());
}

private static void registerAccessFunctions(FunctionRegistry registry) {
    registry.addFunction(Uri.FIRST, new FirstFunction());
    registry.addFunction(Uri.LAST, new LastFunction());
    registry.addFunction(Uri.KEY, new KeyFunction());
    registry.addFunction(Uri.VALUE, new ValueFunction());
    registry.addFunction(Uri.GET_IDX, new AtIndexFunction());
    registry.addFunction(Uri.GET_KEY, new AtKeyFunction());
    registry.addFunction(Uri.SIZE, new SizeOfFunction());
    registry.addFunction(Uri.SUM, new SumFunction());
}

private static void registerNumericalFunctions(FunctionRegistry registry) {
    registry.addFunction(Uri.ADD, new AdditionFunction());
    registry.addFunction(Uri.MULT, new MultiplyFunction());
    registry.addFunction(Uri.SUB, new SubtractFunction());
    registry.addFunction(Uri.DIV, new DivideFunction());
    registry.addFunction(Uri.MODULO, new ModuloFunction());
    registry.addFunction(Uri.GREATER_THAN, new GreaterThanFunction());
    registry.addFunction(
            Uri.GREATER_THAN_EQ,
            new GreaterOrEqualsFunction());
    registry.addFunction(Uri.LESS_THAN, new LessThanFunction());
    registry.addFunction(Uri.LESS_THAN_EQ, new LessOrEqualsFunction());

    registry.addFunction(
            Uri.IS_POSITIVE,
            term -> Term.bool(term.asNum().isPositive()));
    registry.addFunction(
            Uri.IS_ZERO,
            term -> Term.bool(term.asNum().isZero()));
    registry.addFunction(
            Uri.IS_NEGATIVE,
            term -> Term.bool(term.asNum().isNegative()));
    registry.addFunction(
            Uri.IS_INF,
            term -> Term.bool(term.asNum().isInf()));
    registry.addFunction(
            Uri.IS_INF_POS,
            term -> Term.bool(term.asNum().isInfPos()));
    registry.addFunction(
            Uri.IS_INF_NEG,
            term -> Term.bool(term.asNum().isInfNeg()));
    registry.addFunction(
            Uri.IS_NAN,
            term -> Term.bool(term.asNum().isNaN()));
}

private static void registerStringFunctions(FunctionRegistry registry) {
    registry.addFunction(Uri.STR_CONCAT, new StringConcat());
    registry.addFunction(Uri.STR_MOD_NAME, new ModuleFolder());
}

private static void registerTypeFunctions(FunctionRegistry registry) {
    registerNumericalTypeFunctions(registry);
    registerScalarTypeFunctions(registry);
    registerCollectionTypeFunctions(registry);
}

private static void registerNumericalTypeFunctions(
        FunctionRegistry registry) {
    registry.addFunction(Uri.TYPE_TERM, new TermTypeFunction());
    registry.addFunction(Uri.TYPE_NUMERICAL, new NumericalTypeFunction());
    registry.addFunction(Uri.TYPE_INTEGER, new IntegerTypeFunction());
    registry.addFunction(Uri.TYPE_RATIONAL, new RationalTypeFunction());
    registry.addFunction(Uri.TYPE_REAL, new RealTypeFunction());
    registry.addFunction(Uri.TYPE_INF, new InfinityTypeFunction());
}

private static void registerScalarTypeFunctions(FunctionRegistry registry) {
    registry.addFunction(Uri.TYPE_SYMBOLIC, new SymbolicTypeFunction());
    registry.addFunction(Uri.TYPE_BOOLEAN, new BooleanTypeFunction());
    registry.addFunction(Uri.TYPE_STRING, new StringTypeFunction());
    registry.addFunction(Uri.TYPE_VARIABLE, new VariableTypeFunction());
    registry.addFunction(Uri.TYPE_EREF, new ReferenceTypeFunction());
    registry.addFunction(
            Uri.TYPE_FREF,
            new FunctionReferenceTypeFunction());
}

private static void registerCollectionTypeFunctions(
        FunctionRegistry registry) {
    registry.addFunction(Uri.TYPE_COLLECTION, new CollectionTypeFunction());
    registry.addFunction(Uri.TYPE_LIST, new ListTypeFunction());
    registry.addFunction(Uri.TYPE_SET, new SetTypeFunction());
    registry.addFunction(Uri.TYPE_TUPLE, new TupleTypeFunction());
    registry.addFunction(Uri.TYPE_KEY_VALUE, new KeyValueTypeFunction());
}