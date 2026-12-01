public Term apply(Term args) {
    Term javaClass = args.get(JavaClass);
    Term init = args.get(InitKey);
    Term config = args.get(ConfigKey);

    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module).asSym();

    try {
        Function function = createFunction(javaClass.toString());
        configure(function, config);
        initialize(function, init);

        SymbolicTerm uri = createUri(name, module);
        fReg.addFunction(uri, function);

        return Term.fref(uri, fReg);
    } catch (ReflectiveOperationException e) {
        throw functionCreationException(javaClass, e);
    }
}

private Function createFunction(String className)
        throws ReflectiveOperationException {
    Class<? extends Function> functionClass =
            Class.forName(className).asSubclass(Function.class);

    return functionClass.getConstructor().newInstance();
}

private void configure(Function function, Term config) {
    if (config == null || !(function instanceof ConfigurableFunction)) {
        return;
    }

    ConfigurableFunction configurable = (ConfigurableFunction) function;
    configurable.configure(config.asCollection().getMap(), fReg);
}

private void initialize(Function function, Term init) {
    if (init == null || !(function instanceof InitializableFunction)) {
        return;
    }

    InitializableFunction initializable = (InitializableFunction) function;
    initializable.initialize(init);
}

private SymbolicTerm createUri(SymbolicTerm name, SymbolicTerm module) {
    return module == null ? name : name.concat(module);
}

private IllegalStateException functionCreationException(
        Term javaClass, ReflectiveOperationException exception) {
    Throwable cause = exception instanceof InvocationTargetException
            ? ((InvocationTargetException) exception).getTargetException()
            : exception;

    return new IllegalStateException(
            "Unable to create function from class: " + javaClass,
            cause);
}