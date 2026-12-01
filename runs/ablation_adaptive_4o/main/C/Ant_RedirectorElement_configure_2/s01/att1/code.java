public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();

    applyBooleanSetting(alwaysLog, redirector::setAlwaysLog);
    applyBooleanSetting(logError, redirector::setLogError);
    applyBooleanSetting(append, redirector::setAppend);
    applyBooleanSetting(createEmptyFiles, redirector::setCreateEmptyFiles);

    applyStringSetting(outputProperty, redirector::setOutputProperty);
    applyStringSetting(errorProperty, redirector::setErrorProperty);
    applyStringSetting(inputString, redirector::setInputString);
    applyBooleanSetting(logInputString, redirector::setLogInputString);

    configureMapper(inputMapper, sourcefile, redirector::setInput);
    configureMapper(outputMapper, sourcefile, redirector::setOutput);
    configureMapper(errorMapper, sourcefile, redirector::setError);

    applyFilterChains(inputFilterChains, redirector::setInputFilterChains);
    applyFilterChains(outputFilterChains, redirector::setOutputFilterChains);
    applyFilterChains(errorFilterChains, redirector::setErrorFilterChains);

    applyStringSetting(inputEncoding, redirector::setInputEncoding);
    applyStringSetting(outputEncoding, redirector::setOutputEncoding);
    applyStringSetting(errorEncoding, redirector::setErrorEncoding);
}

private void applyBooleanSetting(Boolean setting, java.util.function.Consumer<Boolean> consumer) {
    if (setting != null) {
        consumer.accept(setting);
    }
}

private void applyStringSetting(String setting, java.util.function.Consumer<String> consumer) {
    if (setting != null) {
        consumer.accept(setting);
    }
}

private void configureMapper(Mapper mapper, String sourcefile, java.util.function.Consumer<File[]> consumer) {
    if (mapper != null) {
        try {
            String[] targets = mapper.getImplementation().mapFileName(sourcefile);
            if (targets != null && targets.length > 0) {
                consumer.accept(toFileArray(targets));
            }
        } catch (NullPointerException e) {
            if (sourcefile != null) {
                throw e;
            }
        }
    }
}

private void applyFilterChains(Vector filterChains, java.util.function.Consumer<Vector> consumer) {
    if (filterChains != null && !filterChains.isEmpty()) {
        consumer.accept(filterChains);
    }
}