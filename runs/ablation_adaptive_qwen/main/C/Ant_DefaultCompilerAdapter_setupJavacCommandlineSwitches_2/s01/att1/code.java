protected Commandline setupJavacCommandlineSwitches(Commandline cmd,
                                                    boolean useDebugLevel)
{
    setupMemoryArguments(cmd);
    setupBasicArguments(cmd);
    setupClasspathAndSourcepath(cmd);
    setupAdvancedArguments(cmd, useDebugLevel);
    addCurrentCompilerArgs(cmd);
    return cmd;
}

private void setupMemoryArguments(Commandline cmd) {
    String memoryParameterPrefix = assumeJava11() ? "-J-" : "-J-X";
    if (memoryInitialSize != null) {
        if (!attributes.isForkedJavac()) {
            attributes.log("Since fork is false, ignoring "
                           + "memoryInitialSize setting.",
                           Project.MSG_WARN);
        } else {
            cmd.createArgument().setValue(memoryParameterPrefix
                                          + "ms" + memoryInitialSize);
        }
    }

    if (memoryMaximumSize != null) {
        if (!attributes.isForkedJavac()) {
            attributes.log("Since fork is false, ignoring "
                           + "memoryMaximumSize setting.",
                           Project.MSG_WARN);
        } else {
            cmd.createArgument().setValue(memoryParameterPrefix
                                          + "mx" + memoryMaximumSize);
        }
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

private void setupClasspathAndSourcepath(Commandline cmd) {
    Path classpath = getCompileClasspath();
    
    // For -sourcepath, use the "sourcepath" value if present.
    // Otherwise default to the "srcdir" value.
    Path sourcepath = (compileSourcepath != null) ? compileSourcepath : src;

    if (assumeJava11()) {
        setupJava11Classpath(cmd, classpath, sourcepath);
    } else {
        setupModernClasspath(cmd, classpath, sourcepath);
    }
}

private void setupJava11Classpath(Commandline cmd, Path classpath, Path sourcepath) {
    cmd.createArgument().setValue("-classpath");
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
    cmd.createArgument().setValue("-classpath");
    cmd.createArgument().setPath(classpath);
    
    // If the buildfile specifies sourcepath="", then don't
    // output any sourcepath.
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

private void setupAdvancedArguments(Commandline cmd, boolean useDebugLevel) {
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
    
    if (optimize) {
        cmd.createArgument().setValue("-O");
    }

    if (depend) {
        if (assumeJava11()) {
            cmd.createArgument().setValue("-depend");
        } else if (assumeJava12()) {
            cmd.createArgument().setValue("-Xdepend");
        } else {
            attributes.log("depend attribute is not supported by the "
                           + "modern compiler", Project.MSG_WARN);
        }
    }
}