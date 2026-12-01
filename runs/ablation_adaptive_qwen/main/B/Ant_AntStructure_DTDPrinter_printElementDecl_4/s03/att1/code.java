public void printElementDecl(PrintWriter out, Project p,
                             String name, Class element) {

    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper ih = getIntrospectionHelper(p, element);
    if (ih == null) {
        return;
    }

    if (Reference.class.equals(element)) {
        printReferenceElement(out, name);
        return;
    }

    Vector nestedElements = getNestedElementsVector(ih, element);
    printElementDeclaration(out, name, nestedElements);
    printAttributeList(out, name, ih);
    
    printNestedElementDeclarations(out, p, ih, nestedElements);
}

private IntrospectionHelper getIntrospectionHelper(Project p, Class element) {
    try {
        return IntrospectionHelper.getHelper(p, element);
    } catch (Throwable t) {
        // Failed to load the class properly.
        return null;
    }
}

private void printReferenceElement(PrintWriter out, String name) {
    StringBuffer sb = new StringBuffer("<!ELEMENT ");
    sb.append(name).append(" EMPTY>").append(LINE_SEP);
    sb.append("<!ATTLIST ").append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");
    sb.append(LINE_SEP).append("          refid IDREF #IMPLIED");
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private Vector getNestedElementsVector(IntrospectionHelper ih, Class element) {
    Vector v = new Vector();
    if (ih.supportsCharacters()) {
        v.addElement("#PCDATA");
    }

    if (TaskContainer.class.isAssignableFrom(element)) {
        v.addElement(TASKS);
    }

    Enumeration e = ih.getNestedElements();
    while (e.hasMoreElements()) {
        v.addElement(e.nextElement());
    }
    return v;
}

private void printElementDeclaration(PrintWriter out, String name, Vector nestedElements) {
    StringBuffer sb = new StringBuffer("<!ELEMENT ");
    sb.append(name).append(" ");

    if (nestedElements.isEmpty()) {
        sb.append("EMPTY");
    } else {
        sb.append("(");
        final int count = nestedElements.size();
        for (int i = 0; i < count; i++) {
            if (i != 0) {
                sb.append(" | ");
            }
            sb.append(nestedElements.elementAt(i));
        }
        sb.append(")");
        if (count > 1 || !nestedElements.elementAt(0).equals("#PCDATA")) {
            sb.append("*");
        }
    }
    sb.append(">");
    out.println(sb);
}

private void printAttributeList(PrintWriter out, String name, IntrospectionHelper ih) {
    StringBuffer sb = new StringBuffer("<!ATTLIST ");
    sb.append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");

    Enumeration e = ih.getAttributes();
    while (e.hasMoreElements()) {
        String attrName = (String) e.nextElement();
        if ("id".equals(attrName)) {
            continue;
        }

        sb.append(LINE_SEP).append("          ")
            .append(attrName).append(" ");
        
        Class type = ih.getAttributeType(attrName);
        String attributeType = getAttributeType(type);
        sb.append(attributeType).append(" #IMPLIED");
    }
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private String getAttributeType(Class type) {
    if (type.equals(Boolean.class) || type.equals(Boolean.TYPE)) {
        return BOOLEAN;
    } else if (Reference.class.isAssignableFrom(type)) {
        return "IDREF";
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        return getEnumeratedAttributeType(type);
    } else if (isEnumClass(type)) {
        return getEnumValuesType(type);
    } else {
        return "CDATA";
    }
}

private boolean isEnumClass(Class type) {
    return type.getSuperclass() != null 
           && type.getSuperclass().getName().equals("java.lang.Enum");
}

private String getEnumeratedAttributeType(Class type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null || values.length == 0 || !areNmtokens(values)) {
            return "CDATA";
        } else {
            StringBuffer sb = new StringBuffer("(");
            for (int i = 0; i < values.length; i++) {
                if (i != 0) {
                    sb.append(" | ");
                }
                sb.append(values[i]);
            }
            sb.append(")");
            return sb.toString();
        }
    } catch (InstantiationException ie) {
        return "CDATA";
    } catch (IllegalAccessException ie) {
        return "CDATA";
    }
}

private String getEnumValuesType(Class type) {
    try {
        Object[] values = (Object[]) type.getMethod("values", (Class[]) null)
            .invoke(null, (Object[]) null);
        if (values.length == 0) {
            return "CDATA";
        } else {
            StringBuffer sb = new StringBuffer('(');
            for (int i = 0; i < values.length; i++) {
                if (i != 0) {
                    sb.append(" | ");
                }
                sb.append(type.getMethod("name", (Class[]) null)
                          .invoke(values[i], (Object[]) null));
            }
            sb.append(")");
            return sb.toString();
        }
    } catch (Exception x) {
        return "CDATA";
    }
}

private void printNestedElementDeclarations(PrintWriter out, Project p, 
                                           IntrospectionHelper ih, Vector nestedElements) {
    final int count = nestedElements.size();
    for (int i = 0; i < count; i++) {
        String nestedName = (String) nestedElements.elementAt(i);
        if (!"#PCDATA".equals(nestedName)
            && !TASKS.equals(nestedName)
            && !TYPES.equals(nestedName)) {
            printElementDecl(out, p, nestedName, ih.getElementType(nestedName));
        }
    }
}