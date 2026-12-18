**Added**
- EntityHitboxData#getLength: the length of the mob along its hitbox parts

**Fixed**
- A part of the GeckoLib mixins on Fabric that did not inject correctly
- GeckoLib mixin injection will no longer fail silently

**Internal**
- Improved javadoc
- Arrows, tridents and llama spit now call MultiPart#hurt (which will call MultiPartEntity#partHurt). 
Other projectiles might be added in the future
- Some of the GeckoLib mixins were moved into GeoRenderEvent hooks
