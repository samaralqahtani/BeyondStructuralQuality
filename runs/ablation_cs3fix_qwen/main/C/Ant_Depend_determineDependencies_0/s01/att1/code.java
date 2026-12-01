private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    
    Hashtable dependencyMap = loadDependencyCache();
    boolean cacheDirty = false;
    
    cacheDirty = processClassFiles(dependencyMap, cacheDirty);
    
    processClasspathDependencies(dependencyMap);
    
    saveDependencyCache(dependencyMap, cacheDirty);
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
}

private Hashtable loadDependencyCache() throws IOException {
    Hashtable dependencyMap = new Hashtable();
    
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    
    return dependencyMap;
}

private boolean processClassFiles(Hashtable dependencyMap, boolean cacheDirty) throws IOException {
    Vector classFiles = getClassFiles(destPath);
    for (Enumeration classfileEnum = classFiles.elements(); classfileEnum.hasMoreElements();) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);
        
        Vector dependencyList = getDependencyList(dependencyMap, info);
        if (dependencyList == null) {
            dependencyList = analyzeClassDependencies(info);
            cacheDirty = true;
            dependencyMap.put(info.className, dependencyList);
        }
        
        updateAffectedClasses(info, dependencyList);
    }
    
    return cacheDirty;
}

private Vector getDependencyList(Hashtable dependencyMap, ClassFileInfo info) {
    if (cache == null) {
        return null;
    }
    
    File cacheFile = new File(cache, CACHE_FILE_NAME);
    if (cacheFile.exists() && cacheFile.lastModified() > info.absoluteFile.lastModified()) {
        return (Vector) dependencyMap.get(info.className);
    }
    
    return null;
}

private Vector analyzeClassDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    
    Vector dependencyList = new Vector();
    for (Enumeration depEnum = analyzer.getClassDependencies(); depEnum.hasMoreElements();) {
        Object dependency = depEnum.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    
    return dependencyList;
}

private void updateAffectedClasses(ClassFileInfo info, Vector dependencyList) {
    for (Enumeration depEnum = dependencyList.elements(); depEnum.hasMoreElements();) {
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

private void processClasspathDependencies(Hashtable dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    
    if (checkPath != null) {
        classpathDependencies = new Hashtable();
        AntClassLoader loader = null;
        try {
            loader = getProject().createClassLoader(checkPath);
            Hashtable classpathFileCache = new Hashtable();
            Object nullFileMarker = new Object();
            
            processDependenciesForClasses(dependencyMap, loader, classpathFileCache, nullFileMarker);
        } finally {
            if (loader != null) {
                loader.cleanup();
            }
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void processDependenciesForClasses(Hashtable dependencyMap, 
                                         AntClassLoader loader, 
                                         Hashtable classpathFileCache, 
                                         Object nullFileMarker) throws IOException {
    for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = (String) e.nextElement();
        log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
        
        Vector dependencyList = (Vector) dependencyMap.get(className);
        Hashtable dependencies = new Hashtable();
        classpathDependencies.put(className, dependencies);
        
        processClassDependencies(className, dependencyList, loader, 
                               classpathFileCache, nullFileMarker, dependencies);
    }
}

private void processClassDependencies(String className, Vector dependencyList, 
                                    AntClassLoader loader, Hashtable classpathFileCache, 
                                    Object nullFileMarker, Hashtable dependencies) throws IOException {
    for (Enumeration e2 = dependencyList.elements(); e2.hasMoreElements();) {
        String dependency = (String) e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        
        Object classpathFileObject = classpathFileCache.get(dependency);
        if (classpathFileObject == null) {
            classpathFileObject = resolveClasspathFile(loader, dependency);
            classpathFileCache.put(dependency, classpathFileObject);
        }
        
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object resolveClasspathFile(AntClassLoader loader, String dependency) throws IOException {
    Object nullFileMarker = new Object();
    
    if (dependency.startsWith("java.") || dependency.startsWith("javax.")) {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        return nullFileMarker;
    }
    
    URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);
    
    if (classURL != null) {
        return createClasspathFileFromURL(classURL);
    }
    
    return nullFileMarker;
}

private Object createClasspathFileFromURL(URL classURL) throws IOException {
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
    
    return new Object();
}

private void saveDependencyCache(Hashtable dependencyMap, boolean cacheDirty) throws IOException {
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}