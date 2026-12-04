"""Render a grip-pose feasibility study from Godot XR Tools' CC0 hand.

Usage: blender -b --python tools/experiments/inspect_xr_hand.py -- SOURCE.gltf OUTPUT.png
This is an art study, not a shipped character asset.
"""
import math
import sys
import bpy
from mathutils import Vector

source, output = sys.argv[sys.argv.index('--') + 1:]
bpy.ops.object.select_all(action='SELECT')
bpy.ops.object.delete(use_global=False)
bpy.ops.import_scene.gltf(filepath=source)
arm = next(o for o in bpy.context.scene.objects if o.type == 'ARMATURE')
for finger in ('Index', 'Middle', 'Ring', 'Little'):
    for joint, angle in (('Proximal', 35), ('Intermediate', 45), ('Distal', 25)):
        bone = arm.pose.bones[f'{finger}_{joint}_R']
        bone.rotation_mode = 'XYZ'
        bone.rotation_euler.x = math.radians(angle)
for joint, angle in (('Proximal', 20), ('Distal', 20)):
    bone = arm.pose.bones[f'Thumb_{joint}_R']
    bone.rotation_mode = 'XYZ'
    bone.rotation_euler.x = math.radians(angle)
bpy.context.view_layer.update()
scene = bpy.context.scene
bpy.ops.object.camera_add(location=(.30, -.31, .29))
cam = bpy.context.object
cam.rotation_euler = (Vector((0, .06, 0)) - cam.location).to_track_quat('-Z', 'Y').to_euler()
cam.data.type = 'ORTHO'
cam.data.ortho_scale = .33
scene.camera = cam
scene.render.engine = 'BLENDER_WORKBENCH'
scene.display.shading.light = 'STUDIO'
scene.display.shading.color_type = 'MATERIAL'
scene.render.resolution_x = 900
scene.render.resolution_y = 900
scene.render.resolution_percentage = 100
scene.render.filepath = output
bpy.ops.render.render(write_still=True)
