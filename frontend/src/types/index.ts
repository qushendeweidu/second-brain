/** 后端统一响应结构 R<T> */
export interface R<T> {
  code: number
  msg: string
  data: T
}

/** 分页请求参数 */
export interface PageDTO {
  pageNum: number
  pageSize: number
}

/** 分页响应 PageResult<T> */
export interface PageResult<T> {
  records: T[]
  total: number
  pageNum: number
  pageSize: number
  pages: number
}

/** 登录 / 注册请求 */
export interface LoginDTO {
  username: string
  password: string
}

/** 登录响应：key 为请求头名，值为 token，可能只返回其中一个 */
export type TokenMap = Partial<Record<'AccessToken' | 'RefreshToken', string>>

/** 用户状态：1 正常，0 禁用 */
export type UserStatus = 0 | 1

/** 用户视图 UserVO（id 类字段后端均为长整型，JSON 统一以字符串传输） */
export interface UserVO {
  id: string
  username: string
  nickName: string | null
  email: string | null
  phone: string | null
  status: UserStatus
  avatar: string | null
  bio: string | null
  roles: string[] | null
  permissions: string[] | null
  userCreateTime: string | null
  userUpdateTime: string | null
  roleCreateTime: string | null
  roleUpdateTime: string | null
}

/** 用户分页查询 UserDTO */
export interface UserQueryDTO {
  pageDTO: PageDTO
  username?: string
  nickName?: string
  email?: string
  phone?: string
  bio?: string
  status?: UserStatus
  roles?: string[]
  permissions?: string[]
  userCreateStartTime?: string
  userCreateEndTime?: string
  userUpdateStartTime?: string
  userUpdateEndTime?: string
}

/** 创建用户 UserCreateDTO */
export interface UserCreateDTO {
  username: string
  password: string
  nickName?: string
  email?: string
  phone?: string
  bio?: string
  status?: UserStatus
}

/** 更新用户 UserUpdateDTO */
export interface UserUpdateDTO {
  id: string
  username?: string
  password?: string
  nickName?: string
  email?: string
  phone?: string
  bio?: string
  status?: UserStatus
}

/** 角色权限 UserRoleVO */
export interface UserRoleVO {
  id: string
  userId: string
  roles: string[]
  permissions: string[]
  createTime: string
  updateTime: string
}

/** 更新角色权限 */
export interface UserRoleUpdateDTO {
  userId: string
  roles?: string[]
  permissions?: string[]
}

/** 个人资料 UserProfileVO */
export interface UserProfileVO {
  userId: string
  nickName: string | null
  email: string | null
  phone: string | null
  avatar: string | null
  bio: string | null
  createTime: string | null
  updateTime: string | null
}

/** 更新个人资料（form-urlencoded） */
export interface UserProfileUpdateDTO {
  userId: string
  nickName?: string
  email?: string
  phone?: string
  bio?: string
  avatar?: string
}

/** java.util.concurrent.TimeUnit 枚举 */
export type TimeUnit =
  | 'NANOSECONDS'
  | 'MICROSECONDS'
  | 'MILLISECONDS'
  | 'SECONDS'
  | 'MINUTES'
  | 'HOURS'
  | 'DAYS'

/** 封禁用户请求 */
export interface BlockUserDTO {
  userId: string
  blockedTime: number
  timeUnit: TimeUnit
  blocked: boolean
}

/** GitHub 回调请求 */
export interface GithubCallbackDTO {
  code: string
  state: string
}

/** 用户限流配置 UserRestrictVO（对应 user_restrict 表一行） */
export interface UserRestrictVO {
  id: string
  userId: string
  restrictRequest: number
  windowSecond: number
  timeUnit: TimeUnit
}

/** 设置/更新用户限流（JSON body） */
export interface RestrictUserDTO {
  userId: string
  restrictRequest: number
  windowSecond: number
  timeUnit: TimeUnit
}

/* ============ 商品 ============ */

/** 商品视图 GoodsVO */
export interface GoodsVO {
  id: string
  name: string
  price: number
  /** 剩余库存数量 */
  stock: number
  image: string | null
  sellerUserId: string
  description: string | null
  /** 商品状态 1:上架 0:下架 */
  status: number
  createTime: string | null
  updateTime: string | null
}

/** 商品分页查询 GoodsQueryDTO */
export interface GoodsQueryDTO {
  name?: string
  sellerUserId?: string
  /** 商品状态 1:上架 0:下架；不传时仅返回在售商品 */
  status?: number
  pageDTO: PageDTO
}

/* ============ 订单 ============ */

/** 订单状态：0 待付款，1 已完成，2 已取消 */
export type OrderStatus = 0 | 1 | 2

/** 订单视图 OrderVO：id 为后端雪花长整型，以字符串传输避免 JS 精度丢失 */
export interface OrderVO {
  id: string
  goodsId: string
  goodsName: string | null
  goodsImage: string | null
  quantity: number
  unitPrice: number
  purchaserAddress: string | null
  sellerAddress: string | null
  purchaserUserId: string
  sellerUserId: string
  goodsStatus: OrderStatus
  createTime: string | null
  updateTime: string | null
}

/** 创建订单 OrderCreateDTO */
export interface OrderCreateDTO {
  goodsId: string
  quantity: number
  /** 收货地址，不传时后端取买家资料第一条地址 */
  purchaserAddress?: string
}

/** 更新订单 OrderUpdateDTO */
export interface OrderUpdateDTO {
  id: string
  purchaserAddress?: string
  goodsStatus?: OrderStatus
}

/** 管理员按用户查询订单 OrderQueryDTO */
export interface OrderQueryDTO {
  userId: string
  goodsStatus?: OrderStatus
  pageDTO: PageDTO
}

/* ============ 地图 ============ */

/** 经纬度查询参数 */
export interface LocationDTO {
  longitude: number
  latitude: number
}

/** 新增收货地址参数 */
export interface AddressDTO {
  userId: string
  address: string
}
