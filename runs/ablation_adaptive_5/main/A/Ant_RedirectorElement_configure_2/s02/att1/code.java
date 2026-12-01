public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();

    configureOptions(redirector);
    configureProperties(redirector);
    configureMappedFiles(redirector, sourcefile);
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
    if (logInputString != null) {
        redirector.setLogInputString(logInputString.booleanValue());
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
}

private void configureMappedFiles(Redirector redirector, String sourcefile) {
    configureInput(redirector, sourcefile);
    configureOutput(redirector, sourcefile);
    configureError(redirector, sourcefile);
}

private void configureInput(Redirector redirector, String sourcefile) {
    if (inputMapper == null) {
        return;
    }

    File[] targets = mapFiles(inputMapper, sourcefile);
    if (targets != null) {
        redirector.setInput(targets);
    }
}

private void configureOutput(Redirector redirector, String sourcefile) {
    if (outputMapper == null) {
        return;
    }

    File[] targets = mapFiles(outputMapper, sourcefile);
    if (targets != null) {
        redirector.setOutput(targets);
    }
}

private void configureError(Redirector redirector, String sourcefile) {
    if (errorMapper == null) {
        return;
    }

    File[] targets = mapFiles(errorMapper, sourcefile);
    if (targets != null) {
        redirector.setError(targets);
    }
}

private File[] mapFiles(Mapper mapper, String sourcefile) {
    String[] targets;

    try {
        targets = mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException exception) {
        if (sourcefile != null) {
            throw exception;
        }
        return null;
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