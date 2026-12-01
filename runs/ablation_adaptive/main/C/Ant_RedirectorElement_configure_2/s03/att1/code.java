public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }
    dieOnCircularReference();
    setRedirectorProperties(redirector);
    setRedirectorMappers(redirector, sourcefile);
    setRedirectorFilterChains(redirector);
    setRedirectorEncodings(redirector);
}

private void setRedirectorProperties(Redirector redirector) {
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

private void setRedirectorMappers(Redirector redirector, String sourcefile) {
    if (inputMapper != null) {
        setRedirectorInputMapper(redirector, sourcefile);
    }
    if (outputMapper != null) {
        setRedirectorOutputMapper(redirector, sourcefile);
    }
    if (errorMapper != null) {
        setRedirectorErrorMapper(redirector, sourcefile);
    }
}

private void setRedirectorInputMapper(Redirector redirector, String sourcefile) {
    String[] inputTargets = mapFileName(inputMapper, sourcefile);
    if (inputTargets != null && inputTargets.length > 0) {
        redirector.setInput(toFileArray(inputTargets));
    }
}

private void setRedirectorOutputMapper(Redirector redirector, String sourcefile) {
    String[] outputTargets = mapFileName(outputMapper, sourcefile);
    if (outputTargets != null && outputTargets.length > 0) {
        redirector.setOutput(toFileArray(outputTargets));
    }
}

private void setRedirectorErrorMapper(Redirector redirector, String sourcefile) {
    String[] errorTargets = mapFileName(errorMapper, sourcefile);
    if (errorTargets != null && errorTargets.length > 0) {
        redirector.setError(toFileArray(errorTargets));
    }
}

private String[] mapFileName(Mapper mapper, String sourcefile) {
    try {
        return mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException enPeaEx) {
        if (sourcefile != null) {
            throw enPeaEx;
        }
        return null;
    }
}

private void setRedirectorFilterChains(Redirector redirector) {
    if (inputFilterChains.size() > 0) {
        redirector.setInputFilterChains(inputFilterChains);
    }
    if (outputFilterChains.size() > 0) {
        redirector.setOutputFilterChains(outputFilterChains);
    }
    if (errorFilterChains.size() > 0) {
        redirector.setErrorFilterChains(errorFilterChains);
    }
}

private void setRedirectorEncodings(Redirector redirector) {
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