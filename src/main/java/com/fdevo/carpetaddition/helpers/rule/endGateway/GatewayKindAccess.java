package com.fdevo.carpetaddition.helpers.rule.endGateway;

/**
 * 让折跃门方块实体记住「这扇门叫什么名字、该显示什么颜色」。
 *
 * <p>服务端把名字和颜色塞进方块实体的 update tag（{@link #UPDATE_KEY} / {@link #UPDATE_COLOR_KEY}），
 * 客户端收到后存在方块实体自己的字段里；渲染时（{@code TheEndGatewayRendererMixin}）读颜色，
 * 把原版紫色光柱改成这扇门自己的颜色。</p>
 */
public interface GatewayKindAccess {
    /** 方块实体 update tag 里的名字键，客户端与服务端共用。 */
    String UPDATE_KEY = "fca_gateway_kind";

    /** 方块实体 update tag 里的颜色键（ARGB int）。 */
    String UPDATE_COLOR_KEY = "fca_gateway_color";

    /** 客户端侧记下的门名字，普通折跃门为 {@code null}。 */
    String fcaGatewayKind();

    /** 客户端侧记下的颜色（ARGB），普通折跃门为 0。 */
    int fcaGatewayColor();
}
