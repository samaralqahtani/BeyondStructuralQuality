public void add(int index, T item) {
    Objects.requireNonNull(item);
    validateIndex(index);
    
    if (shouldSkipAddition(index, item)) {
        return;
    }

    DragDropItem<T> constructedItem = new DragDropItem<>(item);
    addItemAtIndex(index, constructedItem);
    updateDraggable();
    
    setupEventListeners(constructedItem);
}

private void validateIndex(int index) {
    if (index < 0 || index > items.size()) {
        throw new IndexOutOfBoundsException("Index out of bounds");
    }
}

private boolean shouldSkipAddition(int index, T item) {
    return !(index == 0 || index == items.size()) && getAt(index) == item;
}

private void addItemAtIndex(int index, DragDropItem<T> constructedItem) {
    if (index == 0) {
        handleAddFirst(constructedItem);
    } else if (index == items.size()) {
        handleAddLast(constructedItem);
    } else {
        handleAddMiddle(index, constructedItem);
    }
}

private void handleAddFirst(DragDropItem<T> constructedItem) {
    items.addFirst(constructedItem);
    getContent().addComponentAsFirst(constructedItem);
}

private void handleAddLast(DragDropItem<T> constructedItem) {
    items.add(constructedItem);
    getContent().add(constructedItem);
    constructedItem.setDropAfterEnabled(true);
}

private void handleAddMiddle(int index, DragDropItem<T> constructedItem) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, constructedItem);
    getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void setupEventListeners(DragDropItem<T> constructedItem) {
    setupDropBeforeListener(constructedItem);
    setupDropAfterListener(constructedItem);
    setupDragStartListener(constructedItem);
    setupDragEndListener(constructedItem);
}

private void setupDropBeforeListener(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> {
        if (!isValidDropEvent(dropEvent)) {
            return;
        }
        
        DragDropItem<?> sourceDragDropItem = 
            (DragDropItem<?>) dropEvent.getDragSourceComponent().orElseThrow();
        int dropPosition = items.indexOf(dropEvent.getComponent());
        move(dropPosition, (DragDropItem<T>) sourceDragDropItem);
    });
}

private void setupDropAfterListener(DragDropItem<T> constructedItem) {
    constructedItem.addDropAfterListener(dropEvent -> {
        if (!isValidDropEvent(dropEvent)) {
            return;
        }
        
        DragDropItem<?> sourceDragDropItem = 
            (DragDropItem<?>) dropEvent.getDragSourceComponent().orElseThrow();
        int dropPosition = items.indexOf(dropEvent.getComponent());
        move(dropPosition + 1, (DragDropItem<T>) sourceDragDropItem);
    });
}

private boolean isValidDropEvent(DropEvent<DragDropItem<T>> dropEvent) {
    if (dropEvent.getDragSourceComponent().isEmpty()) {
        return false;
    }
    
    return dropEvent.getDragSourceComponent().orElseThrow() instanceof DragDropItem<?> sourceDragDropItem
        && dropEvent.getComponent() instanceof DragDropItem<?> targetDragDropItem
        && itemClazz.equals(targetDragDropItem.getItem().getClass())
        && itemClazz.equals(sourceDragDropItem.getItem().getClass());
}

private void setupDragStartListener(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(dragStartEvent -> {
        items.forEach(it -> it.setDropActive(true));
        
        int draggedIdx = items.indexOf(dragStartEvent.getComponent());
        if (draggedIdx > 0) {
            items.get(draggedIdx - 1).setDropAfterEnabled(false);
        }
        if (draggedIdx < items.size() - 1) {
            items.get(draggedIdx + 1).setDropBeforeEnabled(false);
        }
        
        dragStartEvent.getComponent().setDropActive(false);
        dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
    });
}

private void setupDragEndListener(DragDropItem<T> constructedItem) {
    constructedItem.addDragEndListener(dragEndEvent -> {
        items.forEach(it -> it.setDropActive(false));
        dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
        updateDropTargets();
    });
}