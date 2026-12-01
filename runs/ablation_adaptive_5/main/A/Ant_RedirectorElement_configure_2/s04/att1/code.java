public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();

    configureOptions(redirector);
    configureProperties(redirector);
    configureMappers(redirector, sourcefile);
    configureFilterChains(redirector);
    configureEncodings(redirector);
}

private void configureOptions(Redirector redirector) {
    if (alwaysLog != null) {
        redirector.setAlwaysLog(alwaysLog.booleanValue());
    }
    if (logError != null) {
        redirector.setLogError(logError.booleanValue());
    }
    if (append != null) {
        redirector.setAppend(append.booleanValue());
    }
    if (createEmptyFiles != null) {
        redirector.setCreateEmptyFiles(createEmptyFiles.booleanValue());
    }
}

private void configureProperties(Redirector redirector) {
    if (outputProperty != null) {
        redirector.setOutputProperty(outputProperty);
    }
    if (errorProperty != null) {
        redirector.setErrorProperty(errorProperty);
    }
    if (inputString != null) {
        redirector.setInputString(inputString);
    }
    if (logInputString != null) {
        redirector.setLogInputString(logInputString.booleanValue());
    }
}

private void configureMappers(Redirector redirector, String sourcefile) {
    File[] inputTargets = mapTargets(inputMapper, sourcefile);
    if (inputTargets != null) {
        redirector.setInput(inputTargets);
    }

    File[] outputTargets = mapTargets(outputMapper, sourcefile);
    if (outputTargets != null) {
        redirector.setOutput(outputTargets);
    }

    File[] errorTargets = mapTargets(errorMapper, sourcefile);
    if (errorTargets != null) {
        redirector.setError(errorTargets);
    }
}

private File[] mapTargets(Mapper mapper, String sourcefile) {
    if (mapper == null) {
        return null;
    }

    String[] targets = null;
    try {
        targets = mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException exception) {
        if (sourcefile != null) {
            throw exception;
        }
    }

    return targets == null || targets.length == 0
        ? null
        : toFileArray(targets);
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
    if (inputEncoding != null) {
        redirector.setInputEncoding(inputEncoding);
    }
    if (outputEncoding != null) {
        redirector.setOutputEncoding(outputEncoding);
    }
    if (errorEncoding != null) {
        redirector.setErrorEncoding(errorEncoding);
    }
}