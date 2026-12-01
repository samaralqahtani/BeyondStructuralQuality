protected Commandline setupJavacCommandlineSwitches(Commandline cmd, boolean useDebugLevel) {
    setupMemorySettings(cmd);
    setupWarningAndDeprecation(cmd);
    setupDestinationDirectory(cmd);
    setupClasspathAndSourcepath(cmd);
    setupEncoding(cmd);
    setupDebugSettings(cmd, useDebugLevel);
    setupOptimization(cmd);
    setupDepend(cmd);
    setupVerbose(cmd);
    addCurrentCompilerArgs(cmd);
    return cmd;
}

private void setupMemorySettings(Commandline cmd) {
    String memoryParameterPrefix = assumeJava11() ? "-J-" : "-J-X";
    if (memoryInitialSize != null) {
        handleForkedJavac(cmd, memoryParameterPrefix + "ms" + memoryInitialSize, "memoryInitialSize");
    }
    if (memoryMaximumSize != null) {
        handleForkedJavac(cmd, memoryParameterPrefix + "mx" + memoryMaximumSize, "memoryMaximumSize");
    }
}

private void handleForkedJavac(Commandline cmd, String argument, String settingName) {
    if (!attributes.isForkedJavac()) {
        attributes.log("Since fork is false, ignoring " + settingName + " setting.", Project.MSG_WARN);
    } else {
        cmd.createArgument().setValue(argument);
    }
}

private void setupWarningAndDeprecation(Commandline cmd) {
    if (attributes.getNowarn()) {
        cmd.createArgument().setValue("-nowarn");
    }
    if (deprecation) {
        cmd.createArgument().setValue("-deprecation");
    }
}

private void setupDestinationDirectory(Commandline cmd) {
    if (destDir != null) {
        cmd.createArgument().setValue("-d");
        cmd.createArgument().setFile(destDir);
    }
}

private void setupClasspathAndSourcepath(Commandline cmd) {
    Path classpath = getCompileClasspath();
    Path sourcepath = (compileSourcepath != null) ? compileSourcepath : src;

    cmd.createArgument().setValue("-classpath");
    if (assumeJava11()) {
        setupJava11Classpath(cmd, classpath, sourcepath);
    } else {
        setupModernClasspath(cmd, classpath, sourcepath);
    }
}

private void setupJava11Classpath(Commandline cmd, Path classpath, Path sourcepath) {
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

private void setupModernClasspath(Commandline cmd, Path classpath, Path sourcepath) {
    cmd.createArgument().setPath(classpath);
    if (sourcepath.size() > 0) {
        cmd.createArgument().setValue("-sourcepath");
        cmd.createArgument().setPath(sourcepath);
    }
    setupTargetAndBootClasspath(cmd);
}

private void setupTargetAndBootClasspath(Commandline cmd) {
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

private void setupEncoding(Commandline cmd) {
    if (encoding != null) {
        cmd.createArgument().setValue("-encoding");
        cmd.createArgument().setValue(encoding);
    }
}

private void setupDebugSettings(Commandline cmd, boolean useDebugLevel) {
    if (debug) {
        if (useDebugLevel && !assumeJava11()) {
            String debugLevel = attributes.getDebugLevel();
            cmd.createArgument().setValue(debugLevel != null ? "-g:" + debugLevel : "-g");
        } else {
            cmd.createArgument().setValue("-g");
        }
    } else if (getNoDebugArgument() != null) {
        cmd.createArgument().setValue(getNoDebugArgument());
    }
}

private void setupOptimization(Commandline cmd) {
    if (optimize) {
        cmd.createArgument().setValue("-O");
    }
}

private void setupDepend(Commandline cmd) {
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

private void setupVerbose(Commandline cmd) {
    if (verbose) {
        cmd.createArgument().setValue("-verbose");
    }
}