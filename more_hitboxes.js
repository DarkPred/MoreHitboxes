(function() {
    var exportHitboxAction = new Action({
        id: "export_hitbox",
        name: "Export Hitboxes",
        icon: "flip_to_back",
        description: "Export a file containg the hitbox data",
        category: "file",
        click: function (event) {
            exportHitbox(undefined);
        },
    });
    var createHitboxAnimAction = new Action({
        id: "create_hitbox_anim",
        name: "Create Hitbox Animation",
        icon: "flip_to_back",
        description: "Create an Animation for the Hitbox",
        category: "file",
        click: function (event) {
            createHitboxAnim(undefined);
        },
    });
    var createHitboxBoneAction = new Action({
        id: "create_hitbox_bone",
        name: "Create Hitbox Bone",
        icon: "flip_to_back",
        description: "Create an empty bone for the Hitbox",
        category: "file",
        click: async function (event) {
            let formResult = await createHitboxDialog(false);
            if (!formResult) {
                return;
            }
            let newGroup = createHitboxBone(Cube.uuids[formResult.hitbox_selector], Group.uuids[formResult.bone_selector]);
            if (formResult.copy_hitbox_to_bone) {
                copyCubeToHitbox(Cube.uuids[formResult.hitbox_selector], newGroup);
            }
        },
    });
    var copyCubeToHitboxAction = new Action({
        id: "copy_cube_to_hitbox_action",
        name: "Copy Hitbox Cube to Bone",
        icon: "fa-copy",
        description: "Copy the selected cube to the matching hitbox bone ending in '_hitbox'",
        click: async function (event) {
            let formResult = await createHitboxDialog(true);
            if (!formResult) {
                return;
            }
            copyCubeToHitbox(Cube.uuids[formResult["hitbox_selector"]], Group.uuids[formResult["bone_selector"]]);
        },
    });
    
    async function createHitboxDialog(copy) {
        let hitboxGroup = findGroup("hitboxes");
        if (typeof hitboxGroup === "undefined") {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Missing bone',
                lines: ["Missing a (top-level) bone named 'hitboxes'"]
            }).show();
            return;
        }
        let hitboxOptions = Object.fromEntries(
            Object.entries(hitboxGroup.children)
                .filter(([, v]) => v.type === "cube")
                .map(([, v]) => [v.uuid, v.name])
        );
        if (Object.keys(hitboxOptions).length == 0) {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Missing cube',
                lines: ["Missing a cube in the group named 'hitboxes'"]
            }).show();
            return;
        }
        let selected = Cube.selected[0];
        if (typeof selected === "undefined") {
            selected = Cube.uuids[Object.keys(hitboxOptions)[0]];
        }
        let form = {};
        form["hitbox_selector"] = {
            label: "Target Hitbox",
            type: "select",
            value: selected.uuid,
            options: hitboxOptions
        };
        
        let targetGroup = findGroup(selected.name);
        let options = Object.fromEntries(
            Object.entries(Group.all)
                .filter(([, v]) => {
                    if (copy) {
                        return v.name.includes("_hitbox");
                    }
                    return true;
                })
                .map(([, v]) => [v.uuid, v.name])
        );
        if (typeof targetGroup === "undefined") {
            targetGroup = Group.uuids[Object.keys(options)[0]];
        }
        form["bone_selector"] = {
            label: "Target Group",
            type: "select",
            value: targetGroup.uuid,
            options: options
        };
        if (!copy) {
            form["copy_hitbox_to_bone"] = {
                label: "Copy hitbox cube into new group",
                type: "checkbox",
                value: true
            };
        }

        return await new Promise(resolve => {
            new Dialog({
                id: "select_bone_dialog",
                title: copy ? copyCubeToHitboxAction.name : createHitboxBoneAction.name,
                form,
                onConfirm(result) {
                    resolve(result);
                },
                onCancel() {
                    resolve(false);
                }
            }).show();
        });
    }

	function createHitboxBone(targetHitbox, targetBone) {
		if (typeof targetHitbox === "undefined" || targetHitbox.parent.name !== "hitboxes") {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Invalid selection',
                lines: ["You have to select a cube inside the bone named 'hitboxes'"]
            }).show();
			return;
		}
		if (typeof targetBone === "undefined") {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Missing target',
				lines: [`Make sure that a target bone with that name exists`]
            }).show();
			return;
        }
		targetBone.select();
        let cube_size = [targetHitbox.to[0] - targetHitbox.from[0], targetHitbox.to[1] - targetHitbox.from[1], targetHitbox.to[2] - targetHitbox.from[2]];
        let cube_pos = [targetHitbox.from[0] + cube_size[0] / 2, targetHitbox.from[1], targetHitbox.from[2] + cube_size[2] / 2];
        //Simulate add_group action
        //See BarItems.add_group.click();
		Undo.initEdit({outliner: true, groups: []});
		let lowest_selected = Outliner.selected.concat(Group.multi_selected).filter(n => !n.parent?.selected);
		var add_group = lowest_selected.find(s => s instanceof Group) || lowest_selected[0];
        var base_group = new Group({
            origin: cube_pos,
            name: targetHitbox.name + '_hitbox'
        })
        base_group.setColor(3); //red
        base_group.isOpen = true

        if (lowest_selected.length >= 2 && add_group) {
            base_group.sortInBefore(add_group, 1);
            lowest_selected.forEach((s) => {
                s.addTo(base_group);
            })
        } else {
            base_group.addTo(add_group);
        }

        base_group.init().select();

        //Move pivot point of new bone to bottom center of selected hitbox cube
        //See getSelectionCenter() and onPointerMove() and moveElementsInSpace()
        let actual_pos = THREE.fastWorldPosition(base_group.mesh, new THREE.Vector3());
        let target_point = new THREE.Vector3(cube_pos[0], cube_pos[1], cube_pos[2]);
        let difference = new THREE.Vector3().add(target_point).sub(actual_pos);
    
        let rotation = new THREE.Quaternion();
        base_group.mesh.parent.getWorldQuaternion(rotation);
        difference.applyQuaternion(rotation.invert());

        //Apply in global space
        base_group.origin.V3_add(difference.x, difference.y, difference.z);
        Canvas.updateAllBones([base_group]);


        Undo.finishEdit('Add group', {outliner: true, groups: [base_group]});
        Vue.nextTick(function() {
            updateSelection();
            if (settings.create_rename.value) {
                base_group.rename();
            }
            Blockbench.dispatchEvent('add_group', { object: base_group });
        });
        return base_group;
    }
    
	function copyCubeToHitbox(targetHitbox, targetBone) {
		if (typeof targetHitbox === "undefined" || targetHitbox.parent.name !== "hitboxes") {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Invalid selection',
                lines: ["You have to select a cube inside the bone named 'hitboxes'"]
            }).show();
			return;
        }
        targetHitbox.select();
		//Center pivot point action
		Toolbars.element_origin.children[3].click();
		if (typeof targetBone === "undefined") {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Missing target',
				lines: [`Make sure that a target bone with that name exists`]
            }).show();
			return;
        }
        var cube_mesh = targetHitbox.getMesh();
		//Remove/Overwrite previous cube
		for (let i = targetBone.children.length - 1; i >= 0; i--) {
			if (targetBone.children[0].type === "cube") targetBone.children[0].remove();
		}
		//Copy selected cube
		Clipbench.copy({shiftKey: false});
		targetBone.select();
		//Paste into targetBone
		Clipbench.paste({shiftKey: false});
		var xRot = 0;
		var group = Group.selected[0];
		while (group.parent !== "root") {
			xRot = xRot + group.parent.rotation[0];
			group = group.parent;
		}
		//New cube not yet available
        Blockbench.once("update_view", function (data) {
            let el = data.elements[0];
			//New cube x rotation inverse of all parents
			el.rotation[0] = -xRot;
			el.color = el.parent.color;
            el.visibility = true;
        
            //Move new cube to exact global position of selected hitbox cube
            let actual_pos = THREE.fastWorldPosition(el.mesh, new THREE.Vector3());
            let target_point = THREE.fastWorldPosition(cube_mesh, new THREE.Vector3());
            let difference = new THREE.Vector3().add(target_point).sub(actual_pos);
            
            let rotation = new THREE.Quaternion();
            el.mesh.getWorldQuaternion(rotation);
            difference.applyQuaternion(rotation.invert());

            el.from.V3_add(difference.x, difference.y, difference.z);
            el.to.V3_add(difference.x, difference.y, difference.z);
            //Center pivot of new cube to get correct rotation
			el.select();
		    Toolbars.element_origin.children[3].click();
		    //Draw new cube
			Canvas.updateAll();
		});
	}
    function createHitboxAnim() {
		let animator = Timeline.selected_animator;
		if (animator === null || !animator.group.name.includes("_hitbox")) {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Incorrect target',
				lines: ["Make sure to select a bone with _hitbox in its name"]
            }).show();
			return;
		}
		let group = animator.group;
		/*let parents = [];
		while (group != "root") {
			parents.unshift(group);
			group = group.parent;
		}*/
		for (let i = Timeline.keyframes.length - 1; i >= 0; i--) {
			if (Timeline.keyframes[i].animator.name === animator.name) {
				Timeline.keyframes[i].remove();
			}
		}
		if (group.children.length > 0) {
			animator.rotation_global = true;
			let rotation = group.children[0].rotation;
			animator.createKeyframe({x: -rotation[0], y: rotation[1], z: -rotation[2]}, 0, "rotation", true);
		}
	}
    
    function exportHitbox() {
        var output;
        var group = findGroup("hitboxes");
        var elements = [];
        if (group !== undefined) {
            for (var i = 0; i < group.children.length; i++) {
                var cube = group.children[i];
                let size = [cube.to[0] - cube.from[0], cube.to[1] - cube.from[1], cube.to[2] - cube.from[2]];
                //invert offset to match minecraft rotation system
                let offset = [-(cube.from[0] + size[0] / 2), cube.from[1], -(cube.from[2] + size[2] / 2)];
                let element  = {name: cube.name, pos: [offset[0], offset[1], offset[2]], width: size[0], height: size[1]};
                let ref = findGroup(cube.name + "_hitbox");
                if (ref !== undefined) {
                    element["ref"] = ref.name;
                }
                if (cube.name.includes("attack")) {
                    element["is_attack_box"] = true;
                }
                elements.push(element);
            }
        }
        var addAnchor = (group) => {
            if (group !== undefined) {
                elements.push({name: group.name, pos: [-group.origin[0], group.origin[1], -group.origin[2]], ref: group.name, is_anchor: true});
            }
        }
        addAnchor(findGroup("rider_pos"));
        addAnchor(findGroup("grab_pos"));
		output = {elements: elements};

        Blockbench.export({
            type : 'Hitboxes File (.json)',
            extensions: ['json'],
            savetype: 'json',
            name: Project.geometry_name,
            content: autoStringify(output),
            resource_id: 'more_hitbox_data'
        });
    }
    
    function findGroup(name) {
        return Group.all.find((group) => group.name === name);
    }
    
    // var helpMenu;
	var onBedrockCompile;
    
    Plugin.register('more_hitboxes', {
        title: 'More Hitboxes',
        author: 'DarkPred',
        icon: 'fa-cubes',
        description: 'Allows creating and exporting Hitboxes',
        tags: ["Minecraft: Java Edition"],
        version: '2.5.1',
        variant: 'desktop',
    
        onload() {
			console.log("loading");
            MenuBar.addAction(exportHitboxAction, 'file.export');
			MenuBar.addAction(createHitboxAnimAction, 'animation');
			MenuBar.addAction(createHitboxBoneAction, 'tools')
			MenuBar.addAction(copyCubeToHitboxAction, 'tools')
			onBedrockCompile = Codecs.bedrock.on("compile", function(data) {
				let bones = data.model["minecraft:geometry"][0].bones;
				
                for (let i = bones.length - 1; i >= 0; i--) {
                    if (bones[i] == undefined) {
                        //Export manually disabled
                    } else if (bones[i].name == "hitboxes") {
						bones.splice(i, 1);
					} else if (bones[i].name.includes("hitbox")) {
						bones[i].cubes = []
					}
				}
			});
        },
        onunload() {
			onBedrockCompile.delete();
            exportHitboxAction.delete();
            createHitboxAnimAction.delete();
			createHitboxBoneAction.delete();
			copyCubeToHitboxAction.delete();
        },
        oninstall() {},
        onuninstall() {}
    });
})();