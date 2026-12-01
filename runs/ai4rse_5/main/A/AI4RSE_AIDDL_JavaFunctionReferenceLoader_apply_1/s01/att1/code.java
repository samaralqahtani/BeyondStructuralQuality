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
    } catch (InvocationTargetException e) {
        e.getTargetException().printStackTrace();
        return exitWithFailure(e);
    } catch (ReflectiveOperationException | IllegalArgumentException | SecurityException e) {
        return exitWithFailure(e);
    }
}

private Function createFunction(String className)
        throws ReflectiveOperationException {
    Class<?> serviceClass = Class.forName(className);
    return (Function) serviceClass.getConstructor().newInstance();
}

private void configure(Function function, Term config) {
    if (config != null && function instanceof ConfigurableFunction) {
        ConfigurableFunction configurable = (ConfigurableFunction) function;
        configurable.configure(config.asCollection().getMap(), fReg);
    }
}

private void initialize(Function function, Term init) {
    if (init != null && function instanceof InitializableFunction) {
        InitializableFunction initializable = (InitializableFunction) function;
        initializable.initialize(init);
    }
}

private SymbolicTerm createUri(SymbolicTerm name, SymbolicTerm module) {
    return module == null ? name : name.concat(module);
}

private Term exitWithFailure(Throwable failure) {
    failure.printStackTrace();
    System.exit(1);
    return null;
}