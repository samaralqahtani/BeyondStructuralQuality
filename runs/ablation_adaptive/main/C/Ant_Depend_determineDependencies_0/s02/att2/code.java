private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
    boolean cacheDirty = false;

    Hashtable dependencyMap = new Hashtable();
    File cacheFile = null;
    boolean cacheFileExists = true;
    long cacheLastModified = Long.MAX_VALUE;

    if (cache != null) {
        cacheFile = new File(cache, CACHE_FILE_NAME);
        cacheFileExists = cacheFile.exists();
        cacheLastModified = cacheFile.lastModified();
        if (cacheFileExists) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }

    Enumeration classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector dependencyList = null;
        if (cache != null) {
            if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
                dependencyList = (Vector) dependencyMap.get(info.className);
            }
        }

        if (dependencyList == null) {
            dependencyList = getDependenciesFromClassFile(info);
            cacheDirty = true;
            dependencyMap.put(info.className, dependencyList);
        }

        updateAffectedClassMap(dependencyList, info);
    }

    updateClasspathDependencies(dependencyMap);
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private Vector getDependenciesFromClassFile(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector dependencyList = new Vector();
    Enumeration depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        Object o = depEnum.nextElement();
        dependencyList.addElement(o);
        log("Class " + info.className + " depends on " + o, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClassMap(Vector dependencyList, ClassFileInfo info) {
    Enumeration depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = (String) depEnum.nextElement();
        Hashtable affectedClasses = (Hashtable) affectedClassMap.get(dependentClass);
        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependentClass, affectedClasses);
        }
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void updateClasspathDependencies(Hashtable dependencyMap) throws IOException {
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        classpathDependencies = new Hashtable();
        AntClassLoader loader = null;
        try {
            loader = getProject().createClassLoader(checkPath);
            Hashtable classpathFileCache = new Hashtable();
            Object nullFileMarker = new Object();
            Enumeration e = dependencyMap.keys();
            while (e.hasMoreElements()) {
                String className = (String) e.nextElement();
                Vector dependencyList = (Vector) dependencyMap.get(className);
                Hashtable dependencies = new Hashtable();
                classpathDependencies.put(className, dependencies);
                Enumeration e2 = dependencyList.elements();
                while (e2.hasMoreElements()) {
                    String dependency = (String) e2.nextElement();
                    updateClasspathFileCache(loader, classpathFileCache, nullFileMarker, className, dependency, dependencies);
                }
            }
        } finally {
            if (loader != null) {
                loader.cleanup();
            }
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void updateClasspathFileCache(AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker, String className, String dependency, Hashtable dependencies) throws IOException {
    Object classpathFileObject = classpathFileCache.get(dependency);
    if (classpathFileObject == null) {
        classpathFileObject = getClasspathFileObject(loader, dependency, nullFileMarker);
        classpathFileCache.put(dependency, classpathFileObject);
    }
    if (classpathFileObject != nullFileMarker) {
        File jarFile = (File) classpathFileObject;
        dependencies.put(jarFile, jarFile);
    }
}

private Object getClasspathFileObject(AntClassLoader loader, String dependency, Object nullFileMarker) throws IOException {
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        if (classURL != null) {
            return getClasspathFileFromURL(classURL);
        }
    }
    return nullFileMarker;
}

private Object getClasspathFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);
        if (jarFilePath.startsWith("file:")) {
            return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return null;
}