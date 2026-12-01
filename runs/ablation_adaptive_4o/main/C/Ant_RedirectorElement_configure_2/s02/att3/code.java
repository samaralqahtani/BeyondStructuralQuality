public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();

    applySetting(alwaysLog, redirector::setAlwaysLog);
    applySetting(logError, redirector::setLogError);
    applySetting(append, redirector::setAppend);
    applySetting(createEmptyFiles, redirector::setCreateEmptyFiles);
    applySetting(outputProperty, redirector::setOutputProperty);
    applySetting(errorProperty, redirector::setErrorProperty);
    applySetting(inputString, redirector::setInputString);
    applySetting(logInputString, redirector::setLogInputString);

    configureMapper(inputMapper, sourcefile, redirector::setInput);
    configureMapper(outputMapper, sourcefile, redirector::setOutput);
    configureMapper(errorMapper, sourcefile, redirector::setError);

    applyFilterChains(inputFilterChains, redirector::setInputFilterChains);
    applyFilterChains(outputFilterChains, redirector::setOutputFilterChains);
    applyFilterChains(errorFilterChains, redirector::setErrorFilterChains);

    applySetting(inputEncoding, redirector::setInputEncoding);
    applySetting(outputEncoding, redirector::setOutputEncoding);
    applySetting(errorEncoding, redirector::setErrorEncoding);
}

private <T> void applySetting(T setting, SettingApplier<T> applier) {
    if (setting != null) {
        applier.apply(setting);
    }
}

private void configureMapper(Mapper mapper, String sourcefile, FileArraySettingApplier applier) {
    if (mapper != null) {
        try {
            String[] targets = mapper.getImplementation().mapFileName(sourcefile);
            if (targets != null && targets.length > 0) {
                applier.apply(toFileArray(targets));
            }
        } catch (NullPointerException e) {
            if (sourcefile != null) {
                throw e;
            }
        }
    }
}

private void applyFilterChains(Vector filterChains, FilterChainSettingApplier applier) {
    if (!filterChains.isEmpty()) {
        applier.apply(filterChains);
    }
}

@FunctionalInterface
private interface SettingApplier<T> {
    void apply(T value);
}

@FunctionalInterface
private interface FileArraySettingApplier {
    void apply(File[] files);
}

@FunctionalInterface
private interface FilterChainSettingApplier {
    void apply(Vector chains);
}