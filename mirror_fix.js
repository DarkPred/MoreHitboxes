(function() {
    var toggleElementPropertyFixedAction = new Action({
        id: "toggle_mirror_uv_fix_action",
        name: "Mirror UV Fixed",
        icon: "icon-mirror_x",
        description: "Mirror on the x axis. Fixed",
        category: "transform",
        click: function (event) {
            toggleElementPropertyFixed();
        },
    });
	new Toggle('toggle_mirror_uv_fix', {
		icon: 'icon-mirror_x',
		category: 'transform',
		condition: () => (Modes.edit || Modes.paint) && UVEditor.isBoxUV(),
		onChange() {toggleElementPropertyFixed('mirror_uv')}
	});
	function toggleElementPropertyFixed() {
	    if ((!Modes.edit && !Modes.paint) || !UVEditor.isBoxUV()) {
            new Dialog({
                id: 'mirror_fix_dialog',
                title: 'Wrong UV Mode',
                lines: ["You need to be in BoxUV Mode"]
            }).show();
			return;
	    }
		if (Group.selected.length == 0 && Cube.selected.length == 0) {
            new Dialog({
                id: 'mirror_fix_dialog',
                title: 'Invalid selection',
                lines: ["You have to select at least one group or cube"]
            }).show();
			return;
		}
		let groups = Group.selected;
		let cubes = Cube.selected;
		let state = false;
		if (groups.length != 0) {
		    state = groups[0].mirror_uv;
		} else {
		    state = cubes[0].mirror_uv;
		}
		if (state === undefined) {
		    state = false;
		}
        cubes.forEach((c) => {
            groups.push(c.parent);
        });
        groups.forEach((g) => {
            g.children.forEach((c) => {
                 if (c instanceof Cube) {
                    c.mirror_uv = !state;
                    if (c.preview_controller.updateUV) {
                        c.preview_controller.updateUV(c);
                    }
                 }
            });
            g.mirror_uv = !state;
        });
        BarItems.toggle_mirror_uv.value = !state;
        BarItems.toggle_mirror_uv.updateEnabledState();
        BarItems.toggle_mirror_uv_fix.value = !state;
        BarItems.toggle_mirror_uv_fix.updateEnabledState();
	}

	var onBlockbenchSelection;
	function updateToggle(toggle, key) {
		if (!Condition(toggle.condition)) return;
		let first = Group.selected.find(element => element['mirror_uv'] != undefined);
		if (first === undefined) {
		    first = Outliner.selected.find(element => element['mirror_uv'] != undefined);
		}
		let value = first && first['mirror_uv'];
		toggle.value = !!value;
		toggle.updateEnabledState();
	}

    Plugin.register('mirror_fix', {
        title: 'Mirror UV Fix',
        author: 'DarkPred',
        icon: 'icon-mirror_x',
        description: 'Box UV can now mirror groups',
        tags: ["Minecraft: Java Edition"],
        version: '0.0.8',
        variant: 'desktop',
    
        onload() {
			console.log("loading mirror_fix");
			MenuBar.addAction(toggleElementPropertyFixedAction, 'tools');
			Toolbars.uv_editor.add(BarItems.toggle_mirror_uv_fix);
			onBlockbenchSelection = Blockbench.on('update_selection', () => {
                updateToggle(BarItems.toggle_mirror_uv_fix, 'mirror_uv');
            });
        },
        onunload() {
            onBlockbenchSelection.delete();
            BarItems.toggle_mirror_uv_fix.delete();
            toggleElementPropertyFixedAction.delete();
        },
        oninstall() {},
        onuninstall() {}
    });
})();