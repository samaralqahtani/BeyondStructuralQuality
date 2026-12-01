protected Commandline setupJavacCommandlineSwitches(Commandline cmd, boolean useDebugLevel) {
    Path classpath = getCompileClasspath();
    Path sourcepath = getSourcePath();
    String memoryParameterPrefix = getMemoryParameterPrefix();

    setMemoryInitialSize(cmd, memoryParameterPrefix);
    setMemoryMaximumSize(cmd, memoryParameterPrefix);
    setNowarn(cmd);
    setDeprecation(cmd);
    setDestDir(cmd);
    setClasspath(cmd, classpath, sourcepath);
    setEncoding(cmd);
    setDebug(cmd, useDebugLevel);
    setOptimize(cmd);
    setDepend(cmd);
    setVerbose(cmd);
    addCurrentCompilerArgs(cmd);

    return cmd;
}

private Path getSourcePath() {
    return compileSourcepath != null ? compileSourcepath : src;
}

private String getMemoryParameterPrefix() {
    return assumeJava11() ? "-J-" : "-J-X";
}

private void setMemoryInitialSize(Commandline cmd, String memoryParameterPrefix) {
    if (memoryInitialSize != null) {
        if (!attributes.isForkedJavac()) {
            attributes.log("Since fork is false, ignoring memoryInitialSize setting.", Project.MSG_WARN);
        } else {
            cmd.createArgument().setValue(memoryParameterPrefix + "ms" + memoryInitialSize);
        }
    }
}

private void setMemoryMaximumSize(Commandline cmd, String memoryParameterPrefix) {
    if (memoryMaximumSize != null) {
        if (!attributes.isForkedJavac()) {
            attributes.log("Since fork is false, ignoring memoryMaximumSize setting.", Project.MSG_WARN);
        } else {
            cmd.createArgument().setValue(memoryParameterPrefix + "mx" + memoryMaximumSize);
        }
    }
}

private void setNowarn(Commandline cmd) {
    if (attributes.getNowarn()) {
        cmd.createArgument().setValue("-nowarn");
    }
}

private void setDeprecation(Commandline cmd) {
    if (deprecation) {
        cmd.createArgument().setValue("-deprecation");
    }
}

private void setDestDir(Commandline cmd) {
    if (destDir != null) {
        cmd.createArgument().setValue("-d");
        cmd.createArgument().setFile(destDir);
    }
}

private void setClasspath(Commandline cmd, Path classpath, Path sourcepath) {
    cmd.createArgument().setValue("-classpath");
    if (assumeJava11()) {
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
    } else {
        setClasspathForModernJava(cmd, classpath, sourcepath);
    }
}

private void setClasspathForModernJava(Commandline cmd, Path classpath, Path sourcepath) {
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

private void setEncoding(Commandline cmd) {
    if (encoding != null) {
        cmd.createArgument().setValue("-encoding");
        cmd.createArgument().setValue(encoding);
    }
}

private void setDebug(Commandline cmd, boolean useDebugLevel) {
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

private void setOptimize(Commandline cmd) {
    if (optimize) {
        cmd.createArgument().setValue("-O");
    }
}

private void setDepend(Commandline cmd) {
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

private void setVerbose(Commandline cmd) {
    if (verbose) {
        cmd.createArgument().setValue("-verbose");
    }
}