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
            let targetHitbox = Cube.uuids[formResult.hitbox_selector];
            let targetBone = Group.uuids[formResult.bone_selector];
            if (!validateTargets(targetHitbox, targetBone)) {
                return;
            }
            Undo.initEdit({outliner: true, groups: [], elements: []});
            let newGroup = createHitboxBone(targetHitbox, targetBone);
            let newElements = [];
            if (formResult.copy_hitbox_to_bone) {
                newElements.push(createHitboxCube(targetHitbox, newGroup));
            }
            Undo.finishEdit('Create hitbox bone', {outliner: true, groups: [newGroup], elements: newElements});
            Vue.nextTick(function() {
                updateSelection();
                if (settings.create_rename.value) {
                    newGroup.rename();
                }
                Blockbench.dispatchEvent('add_group', { object: newGroup });
            });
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
            let targetHitbox = Cube.uuids[formResult.hitbox_selector];
            let targetBone = Group.uuids[formResult.bone_selector];
            if (!validateTargets(targetHitbox, targetBone)) {
                return;
            }
            //Remove/Overwrite previous cubes
            let oldCubes = targetBone.children.filter(child => child instanceof Cube);
            Undo.initEdit({outliner: true, elements: oldCubes});
            oldCubes.forEach(cube => cube.remove());
            let newCube = createHitboxCube(targetHitbox, targetBone);
            Undo.finishEdit('Copy hitbox cube to bone', {outliner: true, elements: [newCube]});
            updateSelection();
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
        if (typeof selected === "undefined" || !(selected.uuid in hitboxOptions)) {
            selected = Cube.uuids[Object.keys(hitboxOptions)[0]];
        }
        let form = {};
        form["hitbox_selector"] = {
            label: "Target Hitbox",
            type: "select",
            value: selected.uuid,
            options: hitboxOptions
        };
        
        let targetGroup = findGroup(copy ? selected.name + "_hitbox" : selected.name);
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
        if (Object.keys(options).length == 0) {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Missing bone',
                lines: [copy ? "Missing a bone with '_hitbox' in its name" : "Missing a bone"]
            }).show();
            return;
        }
        if (typeof targetGroup === "undefined" || !(targetGroup.uuid in options)) {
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

    function validateTargets(targetHitbox, targetBone) {
        if (typeof targetHitbox === "undefined" || targetHitbox.parent.name !== "hitboxes") {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Invalid selection',
                lines: ["You have to select a cube inside the bone named 'hitboxes'"]
            }).show();
            return false;
        }
        if (typeof targetBone === "undefined") {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Missing target',
                lines: [`Make sure that a target bone with that name exists`]
            }).show();
            return false;
        }
        return true;
    }

    /**
     * Creates a new bone inside targetBone with its pivot at the bottom center of targetHitbox.
     * Must be called inside an Undo edit that covers the outliner.
     */
    function createHitboxBone(targetHitbox, targetBone) {
        let cube_size = [targetHitbox.to[0] - targetHitbox.from[0], targetHitbox.to[1] - targetHitbox.from[1], targetHitbox.to[2] - targetHitbox.from[2]];
        let cube_pos = [targetHitbox.from[0] + cube_size[0] / 2, targetHitbox.from[1], targetHitbox.from[2] + cube_size[2] / 2];
        let base_group = new Group({
            origin: cube_pos,
            name: targetHitbox.name + '_hitbox'
        });
        base_group.setColor(3); //red
        base_group.isOpen = true;
        base_group.addTo(targetBone);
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
        return base_group;
    }

    /**
     * Creates a copy of targetHitbox inside targetBone at the same global position.
     * Its x rotation is the inverse of all parent bones of targetBone.
     * Must be called inside an Undo edit that covers the outliner.
     */
    function createHitboxCube(targetHitbox, targetBone) {
        let size = [targetHitbox.to[0] - targetHitbox.from[0], targetHitbox.to[1] - targetHitbox.from[1], targetHitbox.to[2] - targetHitbox.from[2]];
        //Global center of the hitbox cube
        targetHitbox.mesh.updateWorldMatrix(true, false);
        let world_center = targetHitbox.mesh.localToWorld(new THREE.Vector3(
            targetHitbox.from[0] + size[0] / 2 - targetHitbox.origin[0],
            targetHitbox.from[1] + size[1] / 2 - targetHitbox.origin[1],
            targetHitbox.from[2] + size[2] / 2 - targetHitbox.origin[2]
        ));
        //Same point in the coordinate space of targetBone
        targetBone.mesh.updateWorldMatrix(true, false);
        let local_center = targetBone.mesh.worldToLocal(world_center);
        let center = [local_center.x + targetBone.origin[0], local_center.y + targetBone.origin[1], local_center.z + targetBone.origin[2]];
        let xRot = 0;
        for (let group = targetBone; group.parent instanceof Group; group = group.parent) {
            xRot += group.parent.rotation[0];
        }
        //Pivot at the center so the rotation keeps the cube in place
        let cube = new Cube({
            name: targetHitbox.name,
            from: [center[0] - size[0] / 2, center[1] - size[1] / 2, center[2] - size[2] / 2],
            to: [center[0] + size[0] / 2, center[1] + size[1] / 2, center[2] + size[2] / 2],
            origin: center,
            rotation: [-xRot, 0, 0],
            color: targetBone.color,
            visibility: true
        }).addTo(targetBone).init();
        cube.select();
        Canvas.updateAll();
        return cube;
    }

    function createHitboxAnim() {
        let animator = Timeline.selected_animator;
        let group = animator && animator instanceof BoneAnimator ? animator.getGroup() : undefined;
        if (!group || !group.name.includes("_hitbox")) {
            new Dialog({
                id: 'more_hitboxes_dialog',
                title: 'Incorrect target',
                lines: ["Make sure to select a bone with _hitbox in its name"]
            }).show();
            return;
        }
        let cube = group.children.find(child => child instanceof Cube);
        let oldKeyframes = animator.keyframes.slice();
        Undo.initEdit({animations: [Animation.selected], keyframes: oldKeyframes});
        oldKeyframes.forEach(kf => kf.remove());
        if (cube) {
            animator.rotation_global = true;
            let rotation = cube.rotation;
            animator.createKeyframe({x: -rotation[0], y: rotation[1], z: -rotation[2]}, 0, "rotation", false);
        }
        Undo.finishEdit('Create hitbox animation', {animations: [Animation.selected], keyframes: animator.keyframes.slice()});
        Animator.preview();
    }
    
    function exportHitbox() {
        var output;
        var group = findGroup("hitboxes");
        var elements = [];
        if (group !== undefined) {
            for (var i = 0; i < group.children.length; i++) {
                var cube = group.children[i];
                if (cube.type !== "cube") {
                    continue;
                }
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
        version: '2.6.0',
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