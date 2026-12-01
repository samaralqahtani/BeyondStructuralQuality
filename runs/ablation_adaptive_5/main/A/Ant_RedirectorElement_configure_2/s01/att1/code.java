public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();

    applyIfNotNull(alwaysLog, redirector::setAlwaysLog);
    applyIfNotNull(logError, redirector::setLogError);
    applyIfNotNull(append, redirector::setAppend);
    applyIfNotNull(createEmptyFiles, redirector::setCreateEmptyFiles);
    applyIfNotNull(outputProperty, redirector::setOutputProperty);
    applyIfNotNull(errorProperty, redirector::setErrorProperty);
    applyIfNotNull(inputString, redirector::setInputString);
    applyIfNotNull(logInputString, redirector::setLogInputString);

    configureMappedFiles(inputMapper, sourcefile, redirector::setInput);
    configureMappedFiles(outputMapper, sourcefile, redirector::setOutput);
    configureMappedFiles(errorMapper, sourcefile, redirector::setError);

    applyIfNotEmpty(inputFilterChains, redirector::setInputFilterChains);
    applyIfNotEmpty(outputFilterChains, redirector::setOutputFilterChains);
    applyIfNotEmpty(errorFilterChains, redirector::setErrorFilterChains);

    applyIfNotNull(inputEncoding, redirector::setInputEncoding);
    applyIfNotNull(outputEncoding, redirector::setOutputEncoding);
    applyIfNotNull(errorEncoding, redirector::setErrorEncoding);
}

private void configureMappedFiles(
        Mapper mapper,
        String sourcefile,
        java.util.function.Consumer<File[]> setter) {
    if (mapper == null) {
        return;
    }

    String[] targets = mapFileName(mapper, sourcefile);
    if (targets != null && targets.length > 0) {
        setter.accept(toFileArray(targets));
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

private static <T> void applyIfNotNull(
        T value,
        java.util.function.Consumer<? super T> setter) {
    if (value != null) {
        setter.accept(value);
    }
}

private static <T extends java.util.Collection<?>> void applyIfNotEmpty(
        T values,
        java.util.function.Consumer<? super T> setter) {
    if (!values.isEmpty()) {
        setter.accept(values);
    }
}