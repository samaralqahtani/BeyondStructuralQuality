public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();

    configureOptions(redirector);
    configureMappings(redirector, sourcefile);
    configureFilterChains(redirector);
    configureEncodings(redirector);
}

private void configureOptions(Redirector redirector) {
    applyIfPresent(alwaysLog, redirector::setAlwaysLog);
    applyIfPresent(logError, redirector::setLogError);
    applyIfPresent(append, redirector::setAppend);
    applyIfPresent(createEmptyFiles, redirector::setCreateEmptyFiles);
    applyIfPresent(outputProperty, redirector::setOutputProperty);
    applyIfPresent(errorProperty, redirector::setErrorProperty);
    applyIfPresent(inputString, redirector::setInputString);
    applyIfPresent(logInputString, redirector::setLogInputString);
}

private void configureMappings(Redirector redirector, String sourcefile) {
    configureMapping(inputMapper, sourcefile, redirector::setInput);
    configureMapping(outputMapper, sourcefile, redirector::setOutput);
    configureMapping(errorMapper, sourcefile, redirector::setError);
}

private void configureMapping(
        Mapper mapper,
        String sourcefile,
        java.util.function.Consumer<java.io.File[]> targetSetter) {
    if (mapper == null) {
        return;
    }

    String[] targets = mapFileName(mapper, sourcefile);
    if (targets != null && targets.length > 0) {
        targetSetter.accept(toFileArray(targets));
    }
}

private String[] mapFileName(Mapper mapper, String sourcefile) {
    try {
        return mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException exception) {
        if (sourcefile != null) {
            throw exception;
        }
        return null;
    }
}

private void configureFilterChains(Redirector redirector) {
    if (!inputFilterChains.isEmpty()) {
        redirector.setInputFilterChains(inputFilterChains);
    }
    if (!outputFilterChains.isEmpty()) {
        redirector.setOutputFilterChains(outputFilterChains);
    }
    if (!errorFilterChains.isEmpty()) {
        redirector.setErrorFilterChains(errorFilterChains);
    }
}

private void configureEncodings(Redirector redirector) {
    applyIfPresent(inputEncoding, redirector::setInputEncoding);
    applyIfPresent(outputEncoding, redirector::setOutputEncoding);
    applyIfPresent(errorEncoding, redirector::setErrorEncoding);
}

private static <T> void applyIfPresent(
        T value,
        java.util.function.Consumer<? super T> setter) {
    if (value != null) {
        setter.accept(value);
    }
}