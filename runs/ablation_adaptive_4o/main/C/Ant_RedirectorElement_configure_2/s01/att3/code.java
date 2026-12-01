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

private void applyBooleanSetting(Boolean setting, BooleanConsumer applier) {
    if (setting != null) {
        applier.accept(setting.booleanValue());
    }
}

private void applyStringSetting(String setting, StringConsumer applier) {
    if (setting != null) {
        applier.accept(setting);
    }
}

private void configureMapper(Mapper mapper, String sourcefile, FileArrayConsumer applier) {
    if (mapper != null) {
        try {
            String[] targets = mapper.getImplementation().mapFileName(sourcefile);
            if (targets != null && targets.length > 0) {
                applier.accept(toFileArray(targets));
            }
        } catch (NullPointerException e) {
            if (sourcefile != null) {
                throw e;
            }
        }
    }
}

private void applyFilterChains(Vector filterChains, VectorConsumer applier) {
    if (filterChains != null && !filterChains.isEmpty()) {
        applier.accept(filterChains);
    }
}

// Functional interfaces for Java 1.4 compatibility
private interface BooleanConsumer {
    void accept(boolean value);
}

private interface StringConsumer {
    void accept(String value);
}

private interface FileArrayConsumer {
    void accept(File[] files);
}

private interface VectorConsumer {
    void accept(Vector chains);
}