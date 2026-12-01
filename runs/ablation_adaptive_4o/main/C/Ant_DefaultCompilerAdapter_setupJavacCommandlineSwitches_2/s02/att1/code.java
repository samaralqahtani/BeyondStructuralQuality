protected Commandline setupJavacCommandlineSwitches(Commandline cmd, boolean useDebugLevel) {
    setupMemoryArguments(cmd);
    setupWarningAndDeprecation(cmd);
    setupDestinationDirectory(cmd);
    setupClasspathAndSourcepath(cmd);
    setupEncoding(cmd);
    setupDebugging(cmd, useDebugLevel);
    setupOptimization(cmd);
    setupDependency(cmd);
    setupVerbose(cmd);
    addCurrentCompilerArgs(cmd);
    return cmd;
}

private void setupMemoryArguments(Commandline cmd) {
    String memoryParameterPrefix = assumeJava11() ? "-J-" : "-J-X";
    if (memoryInitialSize != null) {
        handleMemoryArgument(cmd, memoryParameterPrefix + "ms" + memoryInitialSize, "memoryInitialSize");
    }
    if (memoryMaximumSize != null) {
        handleMemoryArgument(cmd, memoryParameterPrefix + "mx" + memoryMaximumSize, "memoryMaximumSize");
    }
}

private void handleMemoryArgument(Commandline cmd, String argument, String memoryType) {
    if (!attributes.isForkedJavac()) {
        attributes.log("Since fork is false, ignoring " + memoryType + " setting.", Project.MSG_WARN);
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
        setupClasspathForJava11(cmd, classpath, sourcepath);
    } else {
        setupClasspathForModernJava(cmd, classpath, sourcepath);
    }
}

private void setupClasspathForJava11(Commandline cmd, Path classpath, Path sourcepath) {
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

private void setupClasspathForModernJava(Commandline cmd, Path classpath, Path sourcepath) {
    cmd.createArgument().setPath(classpath);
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

private void setupEncoding(Commandline cmd) {
    if (encoding != null) {
        cmd.createArgument().setValue("-encoding");
        cmd.createArgument().setValue(encoding);
    }
}

private void setupDebugging(Commandline cmd, boolean useDebugLevel) {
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

private void setupDependency(Commandline cmd) {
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