protected Commandline setupJavacCommandlineSwitches(Commandline cmd, boolean useDebugLevel) {
    Path classpath = getCompileClasspath();
    Path sourcepath = getSourcepath();
    String memoryParameterPrefix = getMemoryParameterPrefix();

    handleMemoryInitialSize(cmd, memoryParameterPrefix);
    handleMemoryMaximumSize(cmd, memoryParameterPrefix);
    handleNowarnAttribute(cmd);
    handleDeprecation(cmd);
    handleDestDir(cmd);
    handleClasspath(cmd, classpath, sourcepath);
    handleEncoding(cmd);
    handleDebug(cmd, useDebugLevel);
    handleOptimize(cmd);
    handleDepend(cmd);
    handleVerbose(cmd);

    addCurrentCompilerArgs(cmd);

    return cmd;
}

private Path getSourcepath() {
    return compileSourcepath != null ? compileSourcepath : src;
}

private String getMemoryParameterPrefix() {
    return assumeJava11() ? "-J-" : "-J-X";
}

private void handleMemoryInitialSize(Commandline cmd, String memoryParameterPrefix) {
    if (memoryInitialSize != null) {
        if (!attributes.isForkedJavac()) {
            attributes.log("Since fork is false, ignoring memoryInitialSize setting.", Project.MSG_WARN);
        } else {
            cmd.createArgument().setValue(memoryParameterPrefix + "ms" + memoryInitialSize);
        }
    }
}

private void handleMemoryMaximumSize(Commandline cmd, String memoryParameterPrefix) {
    if (memoryMaximumSize != null) {
        if (!attributes.isForkedJavac()) {
            attributes.log("Since fork is false, ignoring memoryMaximumSize setting.", Project.MSG_WARN);
        } else {
            cmd.createArgument().setValue(memoryParameterPrefix + "mx" + memoryMaximumSize);
        }
    }
}

private void handleNowarnAttribute(Commandline cmd) {
    if (attributes.getNowarn()) {
        cmd.createArgument().setValue("-nowarn");
    }
}

private void handleDeprecation(Commandline cmd) {
    if (deprecation) {
        cmd.createArgument().setValue("-deprecation");
    }
}

private void handleDestDir(Commandline cmd) {
    if (destDir != null) {
        cmd.createArgument().setValue("-d");
        cmd.createArgument().setFile(destDir);
    }
}

private void handleClasspath(Commandline cmd, Path classpath, Path sourcepath) {
    cmd.createArgument().setValue("-classpath");
    if (assumeJava11()) {
        Path cp = createPathForJava11(classpath, sourcepath);
        cmd.createArgument().setPath(cp);
    } else {
        cmd.createArgument().setPath(classpath);
        handleSourcepathForNonJava11(cmd, sourcepath);
    }
}

private Path createPathForJava11(Path classpath, Path sourcepath) {
    Path cp = new Path(project);
    Path bp = getBootClassPath();
    if (bp.size() > 0) {
        cp.append(bp);
    }
    if (extdirs != null) {
        cp.addExtdirs(extdirs);
    }
    cp.append(classpath);
    cp.append(sourcepath);
    return cp;
}

private void handleSourcepathForNonJava11(Commandline cmd, Path sourcepath) {
    if (sourcepath.size() > 0) {
        cmd.createArgument().setValue("-sourcepath");
        cmd.createArgument().setPath(sourcepath);
    }
    if (target != null) {
        cmd.createArgument().setValue("-target");
        cmd.createArgument().setValue(target);
    }
    Path bp = getBootClassPath();
    if (bp.size() > 0) {
        cmd.createArgument().setValue("-bootclasspath");
        cmd.createArgument().setPath(bp);
    }
    if (extdirs != null && extdirs.size() > 0) {
        cmd.createArgument().setValue("-extdirs");
        cmd.createArgument().setPath(extdirs);
    }
}

private void handleEncoding(Commandline cmd) {
    if (encoding != null) {
        cmd.createArgument().setValue("-encoding");
        cmd.createArgument().setValue(encoding);
    }
}

private void handleDebug(Commandline cmd, boolean useDebugLevel) {
    if (debug) {
        if (useDebugLevel && !assumeJava11()) {
            String debugLevel = attributes.getDebugLevel();
            if (debugLevel != null) {
                cmd.createArgument().setValue("-g:" + debugLevel);
            } else {
                cmd.createArgument().setValue("-g");
            }
        } else {
            cmd.createArgument().setValue("-g");
        }
    } else if (getNoDebugArgument() != null) {
        cmd.createArgument().setValue(getNoDebugArgument());
    }
}

private void handleOptimize(Commandline cmd) {
    if (optimize) {
        cmd.createArgument().setValue("-O");
    }
}

private void handleDepend(Commandline cmd) {
    if (depend) {
        if (assumeJava11()) {
            cmd.createArgument().setValue("-depend");
        } else if (assumeJava12()) {
            cmd.createArgument().setValue("-Xdepend");
        } else {
            attributes.log("depend attribute is not supported by the modern compiler", Project.MSG_WARN);
        }
    }
}

private void handleVerbose(Commandline cmd) {
    if (verbose) {
        cmd.createArgument().setValue("-verbose");
    }
}