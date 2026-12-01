public void add(int index, T item) {
    Objects.requireNonNull(item);
    validateIndex(index);
    
    if (shouldSkipAddition(index, item)) {
        return;
    }

    DragDropItem<T> constructedItem = new DragDropItem<>(item);
    addItemAtIndex(index, constructedItem);
    updateDraggable();
    setupDropListeners(constructedItem);
    setupDragListeners(constructedItem);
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
        items.addFirst(constructedItem);
        getContent().addComponentAsFirst(constructedItem);
    } else if (index == items.size()) {
        items.add(constructedItem);
        getContent().add(constructedItem);
        constructedItem.setDropAfterEnabled(true);
    } else {
        DragDropItem<T> currentItemAtTheIndex = items.get(index);
        int componentIndex = getContent().indexOf(currentItemAtTheIndex);
        items.add(index, constructedItem);
        getContent().addComponentAtIndex(componentIndex, constructedItem);
    }
}

private void setupDropListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> handleDropEvent(dropEvent, 0));
    constructedItem.addDropAfterListener(dropEvent -> handleDropEvent(dropEvent, 1));
}

private void handleDropEvent(com.vaadin.flow.component.dnd.DropEvent dropEvent, int positionOffset) {
    if (dropEvent.getDragSourceComponent().isEmpty()) {
        return;
    }
    
    var sourceComponent = dropEvent.getDragSourceComponent().orElseThrow();
    var targetComponent = dropEvent.getComponent();
    
    if (!(sourceComponent instanceof DragDropList.DragDropItem<?> sourceDragDropItem) ||
        !(targetComponent instanceof DragDropList.DragDropItem<?> targetDragDropItem)) {
        return;
    }
    
    if (itemClazz.equals(targetDragDropItem.getItem().getClass()) &&
        itemClazz.equals(sourceDragDropItem.getItem().getClass())) {
        var dropPosition = items.indexOf(targetDragDropItem);
        //unchecked cast is fine as itemClazz is of Class<T> and the item class is always the generic class of the DragDropItem
        move(dropPosition + positionOffset, (DragDropItem<T>) sourceDragDropItem);
    }
}

private void setupDragListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(dragStartEvent -> {
        items.forEach(it -> it.setDropActive(true));
        int draggedIdx = items.indexOf(dragStartEvent.getComponent());
        
        if (draggedIdx > 0) {
            DragDropItem<T> previous = items.get(draggedIdx - 1);
            previous.setDropAfterEnabled(false);
        }
        if (draggedIdx < items.size() - 1) {
            DragDropItem<T> nextItem = items.get(draggedIdx + 1);
            nextItem.setDropBeforeEnabled(false);
        }
        
        dragStartEvent.getComponent().setDropActive(false);
        dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
    });
    
    constructedItem.addDragEndListener(dragEndEvent -> {
        items.forEach(it -> it.setDropActive(false));
        dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
        updateDropTargets();
    });
}