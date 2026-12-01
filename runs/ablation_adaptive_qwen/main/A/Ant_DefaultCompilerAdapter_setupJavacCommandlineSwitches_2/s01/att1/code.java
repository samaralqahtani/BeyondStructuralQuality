protected Commandline setupJavacCommandlineSwitches(Commandline cmd, boolean useDebugLevel) {
    setupMemoryArguments(cmd);
    setupBasicArguments(cmd);
    setupClasspathArguments(cmd);
    setupCompilationArguments(cmd, useDebugLevel);
    addCurrentCompilerArgs(cmd);
    
    return cmd;
}

private void setupMemoryArguments(Commandline cmd) {
    String memoryParameterPrefix = assumeJava11() ? "-J-" : "-J-X";
    
    if (memoryInitialSize != null) {
        handleMemoryArgument(cmd, memoryParameterPrefix, "ms", memoryInitialSize, 
                           "memoryInitialSize");
    }
    
    if (memoryMaximumSize != null) {
        handleMemoryArgument(cmd, memoryParameterPrefix, "mx", memoryMaximumSize, 
                           "memoryMaximumSize");
    }
}

private void handleMemoryArgument(Commandline cmd, String prefix, String type, 
                                 String size, String settingName) {
    if (!attributes.isForkedJavac()) {
        attributes.log("Since fork is false, ignoring " + settingName + " setting.",
                      Project.MSG_WARN);
    } else {
        cmd.createArgument().setValue(prefix + type + size);
    }
}

private void setupBasicArguments(Commandline cmd) {
    if (attributes.getNowarn()) {
        cmd.createArgument().setValue("-nowarn");
    }
    
    if (deprecation) {
        cmd.createArgument().setValue("-deprecation");
    }
    
    if (destDir != null) {
        cmd.createArgument().setValue("-d");
        cmd.createArgument().setFile(destDir);
    }
    
    if (encoding != null) {
        cmd.createArgument().setValue("-encoding");
        cmd.createArgument().setValue(encoding);
    }
    
    if (verbose) {
        cmd.createArgument().setValue("-verbose");
    }
}

private void setupClasspathArguments(Commandline cmd) {
    cmd.createArgument().setValue("-classpath");
    
    Path classpath = getCompileClasspath();
    Path sourcepath = getSourcePath();
    
    if (assumeJava11()) {
        setupJava11Classpath(cmd, classpath, sourcepath);
    } else {
        setupModernClasspath(cmd, classpath, sourcepath);
    }
}

private Path getSourcePath() {
    return compileSourcepath != null ? compileSourcepath : src;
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
    
    addTargetArgument(cmd);
    addBootClassPathArgument(cmd);
    addExtdirsArgument(cmd);
}

private void addTargetArgument(Commandline cmd) {
    if (target != null) {
        cmd.createArgument().setValue("-target");
        cmd.createArgument().setValue(target);
    }
}

private void addBootClassPathArgument(Commandline cmd) {
    Path bp = getBootClassPath();
    if (bp.size() > 0) {
        cmd.createArgument().setValue("-bootclasspath");
        cmd.createArgument().setPath(bp);
    }
}

private void addExtdirsArgument(Commandline cmd) {
    if (extdirs != null && extdirs.size() > 0) {
        cmd.createArgument().setValue("-extdirs");
        cmd.createArgument().setPath(extdirs);
    }
}

private void setupCompilationArguments(Commandline cmd, boolean useDebugLevel) {
    setupDebugArguments(cmd, useDebugLevel);
    
    if (optimize) {
        cmd.createArgument().setValue("-O");
    }
    
    setupDependArgument(cmd);
}

private void setupDebugArguments(Commandline cmd, boolean useDebugLevel) {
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

private void setupDependArgument(Commandline cmd) {
    if (depend) {
        if (assumeJava11()) {
            cmd.createArgument().setValue("-depend");
        } else if (assumeJava12()) {
            cmd.createArgument().setValue("-Xdepend");
        } else {
            attributes.log("depend attribute is not supported by the modern compiler", 
                          Project.MSG_WARN);
        }
    }
}