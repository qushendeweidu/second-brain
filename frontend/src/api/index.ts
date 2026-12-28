import { request } from '@/utils/request'
import type {
  AddressDTO,
  BlockUserDTO,
  GithubCallbackDTO,
  GoodsQueryDTO,
  GoodsVO,
  LocationDTO,
  LoginDTO,
  OrderCreateDTO,
  OrderQueryDTO,
  OrderUpdateDTO,
  OrderVO,
  PageResult,
  RestrictUserDTO,
  TokenMap,
  UserCreateDTO,
  UserProfileUpdateDTO,
  UserProfileVO,
  UserQueryDTO,
  UserRestrictVO,
  UserRoleUpdateDTO,
  UserRoleVO,
  UserUpdateDTO,
  UserVO,
} from '@/types'

/* ============ 认证 ============ */

/**
 * 登录。不携带旧 token，确保后端同时签发长短 token。
 * @param data 用户名与密码
 * @returns 以请求头名为 key 的 token 对象
 */
export const login = (data: LoginDTO) =>
  request<TokenMap>({ url: '/user/login', method: 'post', data, skipAuth: true })

/**
 * 注册（成功不自动登录）。
 * @param data 用户名与密码
 * @returns null
 */
export const register = (data: LoginDTO) =>
  request<null>({ url: '/user/register', method: 'post', data, skipAuth: true })

/* ============ 个人资料 ============ */

/**
 * 获取本人资料。
 * @returns UserProfileVO
 */
export const getMyProfile = () => request<UserProfileVO>({ url: '/user/profile/myself', method: 'get' })

/**
 * 更新资料（JSON body，空值字段不提交）。
 * @param dto 资料字段，userId 必填
 * @returns 是否成功
 */
export const updateProfile = (dto: UserProfileUpdateDTO) => {
  const body: Record<string, unknown> = {}
  Object.entries(dto).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') body[k] = v
  })
  return request<boolean>({ url: '/user/updateUserProfile', method: 'patch', data: body })
}

/**
 * 上传头像（文件字段名 multipartFile，userId 走 query）。
 * @param userId 目标用户 id
 * @param file 图片文件
 * @returns 头像 URL（/file/xxx）
 */
export const uploadAvatar = (userId: string, file: File) => {
  const fd = new FormData()
  fd.append('multipartFile', file)
  return request<string>({ url: '/user/saveUserAvatar', method: 'post', params: { userId }, data: fd })
}

/**
 * 管理员查看指定用户资料。
 * @param userId 用户 id
 * @returns UserProfileVO
 */
export const getUserProfile = (userId: string) =>
  request<UserProfileVO>({ url: `/user/profile/${userId}`, method: 'get' })

/* ============ 用户管理（ADMIN） ============ */

/**
 * 用户分页列表（POST + 嵌套 pageDTO）。
 * @param dto 筛选条件
 * @returns 分页结果
 */
export const listUsers = (dto: UserQueryDTO) =>
  request<PageResult<UserVO>>({ url: '/user/list', method: 'post', data: dto })

/**
 * 用户详情。
 * @param id 用户 id
 * @returns UserVO
 */
export const getUser = (id: string) => request<UserVO>({ url: `/user/${id}`, method: 'get' })

/**
 * 创建用户。
 * @param dto 创建参数
 * @returns 新用户 id
 */
export const createUser = (dto: UserCreateDTO) => request<string>({ url: '/user/create', method: 'post', data: dto })

/**
 * 更新用户（含资料字段）。
 * @param dto 更新参数，id 必填
 * @returns 是否成功
 */
export const updateUser = (dto: UserUpdateDTO) => request<boolean>({ url: '/user/update', method: 'patch', data: dto })

/**
 * 删除用户（级联删除角色、资料与登录态）。
 * @param id 用户 id
 * @returns null
 */
export const deleteUser = (id: string) => request<null>({ url: `/user/${id}`, method: 'delete' })

/* ============ 角色权限（ADMIN） ============ */

/**
 * 获取用户角色权限（无记录时后端返回 40104，调用方静默处理）。
 * @param userId 用户 id
 * @returns UserRoleVO
 */
export const getUserRole = (userId: string) =>
  request<UserRoleVO>({ url: `/user/role/${userId}`, method: 'get', silent: true })

/**
 * 更新角色权限（成功后该用户被强制重登）。
 * @param dto userId + roles/permissions
 * @returns 是否成功
 */
export const updateUserRole = (dto: UserRoleUpdateDTO) =>
  request<boolean>({ url: '/user/role', method: 'patch', data: dto })

/**
 * 删除角色权限。
 * @param userId 用户 id
 * @returns null
 */
export const deleteUserRole = (userId: string) => request<null>({ url: `/user/role/${userId}`, method: 'delete' })

/* ============ 账户管控（ADMIN） ============ */

/**
 * 封禁用户（临时 / 永久）。
 * @param dto 封禁参数
 * @returns null
 */
export const blockUser = (dto: BlockUserDTO) => request<null>({ url: '/user/blockedUser', method: 'post', data: dto })

/**
 * 删除用户登录态（强制下线 / 解除临时封禁）。
 * @param userId 用户 id
 * @returns null
 */
export const deleteUserSecurity = (userId: string) =>
  request<null>({ url: `/user/deleteUserSecurity/${userId}`, method: 'delete' })

/**
 * 设置/更新用户限流（JSON body）。
 * @param dto 限流参数
 * @returns null
 */
export const restrictUser = (dto: RestrictUserDTO) =>
  request<null>({ url: '/user/restrictUserToken', method: 'post', data: dto })

/**
 * 查询用户限流配置（无配置时后端返回 40002，调用方静默处理）。
 * @param userId 用户 id
 * @returns 用户限流配置
 */
export const getUserRestrict = (userId: string) =>
  request<UserRestrictVO>({ url: `/user/restrictUserToken/${userId}`, method: 'get', silent: true })

/* ============ GitHub 绑定 ============
 * 后端三个接口均从 SecurityContext 取当前用户（不再解析请求头 token），
 * 但仍经过 JWT 过滤器，故请求拦截器照常携带双 token。
 */

/**
 * 获取 GitHub 授权地址（裸字符串返回）。
 * @returns 授权 URL
 */
export const githubAuthorize = () =>
  request<string>({ url: '/auth/github/authorize', method: 'get', raw: true, responseType: 'text' }).then((body) => {
    // responseType=text 时错误 R 结构为字符串，尝试解析以给出后端文案
    const text = String(body ?? '').trim()
    if (text.startsWith('{')) {
      const r = JSON.parse(text) as { code: number; msg: string }
      throw new Error(r.msg || '获取授权地址失败')
    }
    if (!/^https?:\/\//.test(text)) throw new Error('获取授权地址失败')
    return text
  })

/**
 * GitHub 回调绑定（空 body 返回）。
 * @param dto code 与 state
 * @returns 无
 */
export const githubCallback = (dto: GithubCallbackDTO) =>
  request<void>({ url: '/auth/github/callback', method: 'post', data: dto, raw: true })

/**
 * 解绑 GitHub（空 body 返回）。
 * @returns 无
 */
export const githubUnbind = () => request<void>({ url: '/auth/github/unbind', method: 'delete', raw: true })

/* ============ 商品 ============ */

/**
 * 商品分页列表（接口需登录）。
 * @param dto 关键字、卖家与分页参数
 * @returns 分页结果
 */
export const listGoods = (dto: GoodsQueryDTO) =>
  request<PageResult<GoodsVO>>({ url: '/shop/goods/list', method: 'post', data: dto })

/**
 * 上传或替换商品图片（仅卖家本人或 ADMIN，后端会再校验一次归属）。
 * @param goodsId 商品 id
 * @param file 图片文件
 * @returns 新的图片对象名，交给 fileUrl 拼成访问地址
 */
export const uploadGoodsImage = (goodsId: string, file: File) => {
  const fd = new FormData()
  fd.append('goodsId', String(goodsId))
  fd.append('file', file)
  return request<string>({ url: '/shop/goods/goods_image', method: 'post', data: fd })
}

/* ============ 订单 ============ */

/**
 * 买家下单（当前登录态作为买家，扣减库存）。
 * @param dto 商品 id、数量与可选收货地址
 * @returns 新订单 id（雪花长整型字符串）
 */
export const createOrder = (dto: OrderCreateDTO) =>
  request<string>({ url: '/shop/order/create', method: 'post', data: dto })

/**
 * 根据订单 id 查询详情（买家、卖家或管理员可见）。
 * @param id 订单 id（雪花长整型字符串）
 * @returns OrderVO
 */
export const getOrder = (id: string) => request<OrderVO>({ url: `/shop/order/${id}`, method: 'get' })

/**
 * 更新订单收货地址或交易状态（买家本人或管理员）。
 * @param dto 订单 id 与待更新字段
 * @returns 是否成功
 */
export const updateOrder = (dto: OrderUpdateDTO) =>
  request<boolean>({ url: '/shop/order/update', method: 'patch', data: dto })

/**
 * 逻辑删除订单（买家本人或管理员）。
 * @param id 订单 id（雪花长整型字符串）
 * @returns null
 */
export const deleteOrder = (id: string) => request<null>({ url: `/shop/order/${id}`, method: 'delete' })

/**
 * 获取当前登录用户作为买家的全部订单（无需传参）。
 * @returns 订单列表
 */
export const getMyOrders = () => request<OrderVO[]>({ url: '/shop/order/my', method: 'get' })

/**
 * 管理员按买家用户 id 分页查询订单。
 * @param dto 用户 id、状态与分页参数
 * @returns 分页结果
 */
export const listUserOrders = (dto: OrderQueryDTO) =>
  request<PageResult<OrderVO>>({ url: '/shop/order/admin/list', method: 'post', data: dto })

/**
 * 管理员批量逻辑删除指定用户作为买家的全部订单。
 * @param userId 买家用户 id
 * @returns 被删除的订单数量
 */
export const deleteUserOrders = (userId: string) =>
  request<number>({ url: `/shop/order/admin/user/${userId}`, method: 'delete' })

/* ============ 地图 ============ */

/**
 * 经纬度反查所在地（后端代理高德 regeo 接口）。
 * @param dto 经纬度，纬度在前端已裁剪到 6 位小数
 * @returns 高德返回的原始 JSON 字符串，调用方需自行 JSON.parse
 */
export const getLocation = (dto: LocationDTO) =>
  request<string>({ url: '/map/getAddress', method: 'get', params: dto })

/* ============ 收货地址 ============ */

/**
 * 查询指定用户的收货地址列表。
 * @param userId 用户 id
 * @returns 地址数组
 */
export const getAddresses = (userId: string) =>
  request<string[]>({ url: `/user/profile/address/${userId}`, method: 'get' })

/**
 * 新增收货地址。
 * @param dto 用户 id 与地址
 * @returns 是否新增成功
 */
export const addAddress = (dto: AddressDTO) =>
  request<boolean>({ url: '/user/profile/address', method: 'post', data: dto })

/**
 * 删除收货地址。
 * @param dto 用户 id 与地址
 * @returns 是否删除成功
 */
export const deleteAddress = (dto: AddressDTO) =>
  request<boolean>({ url: '/user/profile/address', method: 'delete', data: dto })
