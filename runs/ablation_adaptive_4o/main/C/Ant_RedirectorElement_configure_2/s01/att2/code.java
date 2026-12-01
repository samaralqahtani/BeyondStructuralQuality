public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();

    applyBooleanSetting(alwaysLog, new BooleanSettingApplier() {
        public void apply(boolean value) {
            redirector.setAlwaysLog(value);
        }
    });

    applyBooleanSetting(logError, new BooleanSettingApplier() {
        public void apply(boolean value) {
            redirector.setLogError(value);
        }
    });

    applyBooleanSetting(append, new BooleanSettingApplier() {
        public void apply(boolean value) {
            redirector.setAppend(value);
        }
    });

    applyBooleanSetting(createEmptyFiles, new BooleanSettingApplier() {
        public void apply(boolean value) {
            redirector.setCreateEmptyFiles(value);
        }
    });

    applyStringSetting(outputProperty, new StringSettingApplier() {
        public void apply(String value) {
            redirector.setOutputProperty(value);
        }
    });

    applyStringSetting(errorProperty, new StringSettingApplier() {
        public void apply(String value) {
            redirector.setErrorProperty(value);
        }
    });

    applyStringSetting(inputString, new StringSettingApplier() {
        public void apply(String value) {
            redirector.setInputString(value);
        }
    });

    applyBooleanSetting(logInputString, new BooleanSettingApplier() {
        public void apply(boolean value) {
            redirector.setLogInputString(value);
        }
    });

    configureMapper(inputMapper, sourcefile, new FileArraySettingApplier() {
        public void apply(File[] files) {
            redirector.setInput(files);
        }
    });

    configureMapper(outputMapper, sourcefile, new FileArraySettingApplier() {
        public void apply(File[] files) {
            redirector.setOutput(files);
        }
    });

    configureMapper(errorMapper, sourcefile, new FileArraySettingApplier() {
        public void apply(File[] files) {
            redirector.setError(files);
        }
    });

    applyFilterChains(inputFilterChains, new FilterChainSettingApplier() {
        public void apply(Vector chains) {
            redirector.setInputFilterChains(chains);
        }
    });

    applyFilterChains(outputFilterChains, new FilterChainSettingApplier() {
        public void apply(Vector chains) {
            redirector.setOutputFilterChains(chains);
        }
    });

    applyFilterChains(errorFilterChains, new FilterChainSettingApplier() {
        public void apply(Vector chains) {
            redirector.setErrorFilterChains(chains);
        }
    });

    applyStringSetting(inputEncoding, new StringSettingApplier() {
        public void apply(String value) {
            redirector.setInputEncoding(value);
        }
    });

    applyStringSetting(outputEncoding, new StringSettingApplier() {
        public void apply(String value) {
            redirector.setOutputEncoding(value);
        }
    });

    applyStringSetting(errorEncoding, new StringSettingApplier() {
        public void apply(String value) {
            redirector.setErrorEncoding(value);
        }
    });
}

private void applyBooleanSetting(Boolean setting, BooleanSettingApplier applier) {
    if (setting != null) {
        applier.apply(setting.booleanValue());
    }
}

private void applyStringSetting(String setting, StringSettingApplier applier) {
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
    if (filterChains != null && !filterChains.isEmpty()) {
        applier.apply(filterChains);
    }
}

// Functional interfaces for Java 1.4 compatibility
private interface BooleanSettingApplier {
    void apply(boolean value);
}

private interface StringSettingApplier {
    void apply(String value);
}

private interface FileArraySettingApplier {
    void apply(File[] files);
}

private interface FilterChainSettingApplier {
    void apply(Vector chains);
}