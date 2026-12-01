protected Commandline setupJavacCommandlineSwitches(Commandline cmd, boolean useDebugLevel) {
    Path classpath = getCompileClasspath();
    Path sourcepath = getSourcepath();
    String memoryParameterPrefix = assumeJava11() ? "-J-" : "-J-X";
    handleMemorySettings(cmd, memoryParameterPrefix);
    handleWarningSettings(cmd);
    handleDeprecation(cmd);
    handleDestDir(cmd);
    handleClasspathSettings(cmd, classpath, sourcepath);
    handleEncoding(cmd);
    handleDebugSettings(cmd, useDebugLevel);
    handleOptimization(cmd);
    handleDependency(cmd);
    handleVerbose(cmd);
    addCurrentCompilerArgs(cmd);
    return cmd;
}

private Path getSourcepath() {
    return compileSourcepath != null ? compileSourcepath : src;
}

private void handleMemorySettings(Commandline cmd, String memoryParameterPrefix) {
    handleMemorySetting(cmd, memoryParameterPrefix, memoryInitialSize, "ms", "memoryInitialSize");
    handleMemorySetting(cmd, memoryParameterPrefix, memoryMaximumSize, "mx", "memoryMaximumSize");
}

private void handleMemorySetting(Commandline cmd, String memoryParameterPrefix, String memorySize, String memoryType, String settingName) {
    if (memorySize != null) {
        if (!attributes.isForkedJavac()) {
            attributes.log("Since fork is false, ignoring " + settingName + " setting.", Project.MSG_WARN);
        } else {
            cmd.createArgument().setValue(memoryParameterPrefix + memoryType + memorySize);
        }
    }
}

private void handleWarningSettings(Commandline cmd) {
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

private void handleClasspathSettings(Commandline cmd, Path classpath, Path sourcepath) {
    cmd.createArgument().setValue("-classpath");
    if (assumeJava11()) {
        handleJava11Classpath(cmd, classpath, sourcepath);
    } else {
        handleModernClasspath(cmd, classpath, sourcepath);
    }
}

private void handleJava11Classpath(Commandline cmd, Path classpath, Path sourcepath) {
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
    cmd.createArgument().setPath(cp);
}

private void handleModernClasspath(Commandline cmd, Path classpath, Path sourcepath) {
    cmd.createArgument().setPath(classpath);
    if (sourcepath.size() > 0) {
        cmd.createArgument().setValue("-sourcepath");
        cmd.createArgument().setPath(sourcepath);
    }
    if (target != null) {
        cmd.createArgument().setValue("-target");
        cmd.createArgument().setValue(target);
    }
    handleBootClassPath(cmd);
    handleExtdirs(cmd);
}

private void handleBootClassPath(Commandline cmd) {
    Path bp = getBootClassPath();
    if (bp.size() > 0) {
        cmd.createArgument().setValue("-bootclasspath");
        cmd.createArgument().setPath(bp);
    }
}

private void handleExtdirs(Commandline cmd) {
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

private void handleDebugSettings(Commandline cmd, boolean useDebugLevel) {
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

private void handleOptimization(Commandline cmd) {
    if (optimize) {
        cmd.createArgument().setValue("-O");
    }
}

private void handleDependency(Commandline cmd) {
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