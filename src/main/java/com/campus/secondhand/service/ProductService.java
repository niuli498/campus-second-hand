package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.secondhand.dto.ProductPublishRequest;
import com.campus.secondhand.entity.Product;
import com.campus.secondhand.entity.ProductImage;
import com.campus.secondhand.mapper.ProductMapper;
import com.campus.secondhand.mapper.ProductImageMapper;
import com.campus.secondhand.util.FileUploadUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.campus.secondhand.dto.ProductDetailResponse;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.UserMapper;
import java.time.LocalDateTime;
import java.util.List;
import com.campus.secondhand.entity.ProductReview;
import com.campus.secondhand.mapper.ProductReviewMapper;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final ProductImageMapper productImageMapper;
    private final UserMapper userMapper;
    private final ProductReviewMapper productReviewMapper;

    public ProductService(
            ProductMapper productMapper,
            ProductImageMapper productImageMapper,
            UserMapper userMapper,
            ProductReviewMapper productReviewMapper) {

        this.productMapper = productMapper;
        this.productImageMapper = productImageMapper;
        this.userMapper = userMapper;
        this.productReviewMapper = productReviewMapper;
    }

    // 原有 JSON 商品发布方式
    public String publishProduct(
            ProductPublishRequest request,
            Long sellerId) {

        Product product = createProduct(request, sellerId);
        productMapper.insert(product);

        return "商品发布成功！商品正在等待管理员审核。";
    }

    // 发布商品并上传多张图片
    @Transactional(rollbackFor = Exception.class)
    public String publishProduct(
            ProductPublishRequest request,
            Long sellerId,
            List<MultipartFile> images) {

        if (images == null || images.isEmpty()) {
            throw new IllegalArgumentException("请至少上传一张商品图片！");
        }

        if (images.size() > 9) {
            throw new IllegalArgumentException("商品图片最多上传9张！");
        }

        Product product = createProduct(request, sellerId);
        productMapper.insert(product);

        for (int i = 0; i < images.size(); i++) {

            MultipartFile file = images.get(i);

            String imageUrl = FileUploadUtil.uploadImage(
                    file,
                    "products"
            );

            ProductImage productImage = new ProductImage();
            productImage.setProductId(product.getId());
            productImage.setImageUrl(imageUrl);
            productImage.setSortOrder(i);
            productImage.setCreateTime(LocalDateTime.now());

            productImageMapper.insert(productImage);
        }

        return "商品发布成功！已上传"
                + images.size()
                + "张图片，商品正在等待管理员审核。";
    }

    // 创建商品对象
    private Product createProduct(
            ProductPublishRequest request,
            Long sellerId) {

        Product product = new Product();

        product.setSellerId(sellerId);
        product.setProductName(request.getProductName());
        product.setCategory(request.getCategory());
        product.setOriginalPrice(request.getOriginalPrice());
        product.setPrice(request.getPrice());
        product.setSizeInfo(request.getSizeInfo());
        product.setDescription(request.getDescription());
        product.setBargaining(request.getBargaining());
        product.setStock(request.getStock());
        product.setConditionLevel(request.getConditionLevel());

        product.setAuditStatus("PENDING");
        product.setProductStatus("PENDING");
        product.setSalesVolume(0);

        LocalDateTime now = LocalDateTime.now();
        product.setCreateTime(now);
        product.setUpdateTime(now);

        return product;
    }

    // 查询已审核并正式上架的商品
    // 查询已发布商品
    public List<Product> getOnSaleProducts() {
        return getProductsByStatus("ON_SALE");
    }

    /**
     * 查询已售罄商品
     */
    public List<Product> getSoldOutProducts() {

        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();

        queryWrapper.eq("audit_status", "APPROVED")
                .eq("product_status", "SOLD")
                .eq("stock", 0)
                .orderByDesc("create_time");

        List<Product> products = productMapper.selectList(queryWrapper);

        // 为每个商品查询对应的图片
        for (Product product : products) {

            QueryWrapper<ProductImage> imageWrapper = new QueryWrapper<>();

            imageWrapper.eq("product_id", product.getId())
                    .orderByAsc("sort_order");

            List<ProductImage> images =
                    productImageMapper.selectList(imageWrapper);

            product.setImages(
                    images.stream()
                            .map(ProductImage::getImageUrl)
                            .toList()
            );
        }

        return products;
    }

    /**
     * 查询已下架商品
     */
    public List<Product> getOffSaleProducts() {

        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();

        queryWrapper.eq("audit_status", "APPROVED")
                .eq("product_status", "OFF_SALE")
                .orderByDesc("create_time");

        List<Product> products = productMapper.selectList(queryWrapper);

        // 为每个商品查询对应的图片
        for (Product product : products) {

            QueryWrapper<ProductImage> imageWrapper = new QueryWrapper<>();

            imageWrapper.eq("product_id", product.getId())
                    .orderByAsc("sort_order");

            List<ProductImage> images =
                    productImageMapper.selectList(imageWrapper);

            product.setImages(
                    images.stream()
                            .map(ProductImage::getImageUrl)
                            .toList()
            );
        }

        return products;
    }


    // 根据商品状态查询，并加载商品图片
    private List<Product> getProductsByStatus(String status) {

        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();

        queryWrapper.eq("audit_status", "APPROVED")
                .eq("product_status", status)
                .orderByDesc("create_time");

        List<Product> products = productMapper.selectList(queryWrapper);

        // 为每个商品加载对应图片
        for (Product product : products) {

            QueryWrapper<ProductImage> imageWrapper = new QueryWrapper<>();

            imageWrapper.eq("product_id", product.getId())
                    .orderByAsc("sort_order");

            List<ProductImage> images =
                    productImageMapper.selectList(imageWrapper);

            product.setImages(
                    images.stream()
                            .map(ProductImage::getImageUrl)
                            .toList()
            );
        }

        return products;
    }


    // 商家查询自己的全部商品（包含待审核、审核通过、审核拒绝、已售罄和已下架）
    public List<Product> getMerchantProducts(Long merchantId) {

        if (merchantId == null) {
            throw new IllegalArgumentException("商家身份无效");
        }

        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();

        // 只按商家 ID 查询，不限制审核状态和商品状态
        queryWrapper.eq("seller_id", merchantId)
                .orderByDesc("create_time");

        List<Product> products = productMapper.selectList(queryWrapper);

        // 加载每件商品对应的图片
        for (Product product : products) {

            QueryWrapper<ProductImage> imageWrapper = new QueryWrapper<>();

            imageWrapper.eq("product_id", product.getId())
                    .orderByAsc("sort_order");

            List<ProductImage> images =
                    productImageMapper.selectList(imageWrapper);

            product.setImages(
                    images.stream()
                            .map(ProductImage::getImageUrl)
                            .toList()
            );
        }

        return products;
    }

    // 根据商家 ID 查询该店铺已审核并正式上架的商品
    public List<Product> getMerchantOnSaleProducts(Long merchantId) {

        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();

        queryWrapper.eq("seller_id", merchantId)
                .eq("audit_status", "APPROVED")
                .eq("product_status", "ON_SALE")
                .orderByDesc("create_time");

        List<Product> products = productMapper.selectList(queryWrapper);

        // 查询每个商品对应的图片
        for (Product product : products) {

            QueryWrapper<ProductImage> imageWrapper = new QueryWrapper<>();

            imageWrapper.eq("product_id", product.getId())
                    .orderByAsc("sort_order");

            List<ProductImage> images =
                    productImageMapper.selectList(imageWrapper);

            product.setImages(
                    images.stream()
                            .map(ProductImage::getImageUrl)
                            .toList()
            );
        }

        return products;
    }


    // 商品名称搜索及排序
    public List<Product> searchProducts(String keyword, String sort) {

        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();

        // 只查询已审核并正式上架的商品
        queryWrapper.eq("audit_status", "APPROVED")
                .eq("product_status", "ON_SALE");

        // 按商品名称关键词搜索
        if (keyword != null && !keyword.trim().isEmpty()) {
            queryWrapper.like("product_name", keyword.trim());
        }

        // 好评率排序需要先查询商品，再根据评价数据计算
        if (!"rating_desc".equals(sort)) {

            if ("price_asc".equals(sort)) {
                queryWrapper.orderByAsc("price");
            } else if ("price_desc".equals(sort)) {
                queryWrapper.orderByDesc("price");
            } else if ("sales_desc".equals(sort)) {
                queryWrapper.orderByDesc("sales_volume");
            } else {
                queryWrapper.orderByDesc("create_time");
            }
        }

        // 查询商品
        List<Product> products = productMapper.selectList(queryWrapper);

        // 查询每个商品的图片
        for (Product product : products) {

            QueryWrapper<ProductImage> imageWrapper = new QueryWrapper<>();

            imageWrapper.eq("product_id", product.getId())
                    .orderByAsc("sort_order");

            List<ProductImage> images =
                    productImageMapper.selectList(imageWrapper);

            product.setImages(
                    images.stream()
                            .map(ProductImage::getImageUrl)
                            .toList()
            );
        }

        // 按好评率排序
        if ("rating_desc".equals(sort)) {

            Map<Long, Integer> reviewCounts = new HashMap<>();
            Map<Long, Integer> goodCounts = new HashMap<>();

            for (Product product : products) {

                QueryWrapper<ProductReview> reviewWrapper =
                        new QueryWrapper<>();

                reviewWrapper.eq("product_id", product.getId());

                List<ProductReview> reviews =
                        productReviewMapper.selectList(reviewWrapper);

                int total = reviews.size();

                int good = (int) reviews.stream()
                        .filter(review -> review.getRating() != null
                                && review.getRating() >= 4)
                        .count();

                reviewCounts.put(product.getId(), total);
                goodCounts.put(product.getId(), good);
            }

            products.sort(
                    Comparator
                            // 有评价的商品排在前面
                            .comparing((Product p) ->
                                    reviewCounts.getOrDefault(p.getId(), 0) == 0)

                            // 好评率从高到低
                            .thenComparing(
                                    (Product p) -> {
                                        int total = reviewCounts.getOrDefault(
                                                p.getId(), 0);
                                        int good = goodCounts.getOrDefault(
                                                p.getId(), 0);

                                        return total == 0
                                                ? 0.0
                                                : (double) good / total;
                                    },
                                    Comparator.reverseOrder()
                            )

                            // 评价数量从多到少
                            .thenComparing(
                                    (Product p) ->
                                            reviewCounts.getOrDefault(
                                                    p.getId(), 0),
                                    Comparator.reverseOrder()
                            )
            );
        }

        return products;
    }




    // 根据商品 ID 查询商品详情和商家公开信息
    public ProductDetailResponse getProductDetail(Long productId) {

        // 查询商品
        Product product = productMapper.selectById(productId);

        if (product == null) {
            return null;
        }


// 只允许查看审核通过的商品
        if (!"APPROVED".equals(product.getAuditStatus())) {
            return null;
        }

// 只允许查看在售、已售罄和已下架商品
        if (!"ON_SALE".equals(product.getProductStatus())
                && !"SOLD".equals(product.getProductStatus())
                && !"OFF_SALE".equals(product.getProductStatus())) {
            return null;
        }


        // 查询商品图片
        QueryWrapper<ProductImage> imageWrapper = new QueryWrapper<>();
        imageWrapper.eq("product_id", productId)
                .orderByAsc("sort_order");

        List<ProductImage> images =
                productImageMapper.selectList(imageWrapper);

        // 查询商家信息
        User seller = userMapper.selectById(product.getSellerId());

        if (seller == null) {
            return null;
        }

        // 组装商品详情返回对象
        ProductDetailResponse response = new ProductDetailResponse();

        response.setId(product.getId());
        response.setProductName(product.getProductName());
        response.setCategory(product.getCategory());
        response.setOriginalPrice(product.getOriginalPrice());
        response.setPrice(product.getPrice());
        response.setSizeInfo(product.getSizeInfo());
        response.setDescription(product.getDescription());
        response.setBargaining(product.getBargaining());
        response.setStock(product.getStock());
        response.setConditionLevel(product.getConditionLevel());
        response.setSalesVolume(product.getSalesVolume());
        response.setCreateTime(product.getCreateTime());

        response.setImages(
                images.stream()
                        .map(ProductImage::getImageUrl)
                        .toList()
        );

        // 只返回商家公开信息
        response.setSellerId(seller.getId());
        response.setSellerName(seller.getUsername());
        response.setSellerCity(seller.getCity());
        response.setMerchantLevel(seller.getMerchantLevel());

        return response;
    }

    // 管理员查询全部商品，包含待审核、在售、已下架和已售罄商品
    public List<Product> getAllProducts() {

        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();

        queryWrapper.orderByDesc("create_time");

        List<Product> products = productMapper.selectList(queryWrapper);

        // 加载每个商品对应的图片
        for (Product product : products) {

            QueryWrapper<ProductImage> imageWrapper = new QueryWrapper<>();

            imageWrapper.eq("product_id", product.getId())
                    .orderByAsc("sort_order");

            List<ProductImage> images =
                    productImageMapper.selectList(imageWrapper);

            product.setImages(
                    images.stream()
                            .map(ProductImage::getImageUrl)
                            .toList()
            );
        }

        return products;
    }


    // 查询所有待审核商品
    public List<Product> getPendingProducts() {

        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();

        queryWrapper.eq("audit_status", "PENDING")
                .orderByDesc("create_time");

        return productMapper.selectList(queryWrapper);
    }

    // 管理员审核通过
    public String approveProduct(Long productId) {

        Product product = productMapper.selectById(productId);

        if (product == null) {
            return "商品不存在！";
        }

        if (!"PENDING".equals(product.getAuditStatus())) {
            return "该商品不是待审核状态！";
        }

        product.setAuditStatus("APPROVED");

// 根据库存决定商品状态
        if (product.getStock() == null || product.getStock() <= 0) {
            product.setProductStatus("SOLD");
        } else {
            product.setProductStatus("ON_SALE");
        }

        product.setUpdateTime(LocalDateTime.now());

        productMapper.updateById(product);

        return "商品审核通过，已正式上架！";
    }

    // 管理员审核拒绝
    public String rejectProduct(Long productId) {

        Product product = productMapper.selectById(productId);

        if (product == null) {
            return "商品不存在！";
        }

        if (!"PENDING".equals(product.getAuditStatus())) {
            return "该商品不是待审核状态！";
        }

        product.setAuditStatus("REJECTED");
        product.setProductStatus("OFF_SALE");
        product.setUpdateTime(LocalDateTime.now());

        productMapper.updateById(product);

        return "商品审核已拒绝！";
    }

    // 管理员下架任意商家的商品
    @Transactional(rollbackFor = Exception.class)
    public String adminTakeOffSale(Long productId) {

        Product product = productMapper.selectById(productId);

        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }

        if (!"APPROVED".equals(product.getAuditStatus())) {
            throw new IllegalArgumentException("只有审核通过的商品才能下架");
        }

        if (!"ON_SALE".equals(product.getProductStatus())) {
            throw new IllegalArgumentException("当前商品不在售，无法下架");
        }

        product.setProductStatus("OFF_SALE");
        product.setUpdateTime(LocalDateTime.now());

        productMapper.updateById(product);

        return "商品已成功下架";
    }

    // 商家下架自己的商品
    @Transactional(rollbackFor = Exception.class)
    public void takeOffSale(Long productId, Long sellerId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }
        if (!product.getSellerId().equals(sellerId)) {
            throw new IllegalArgumentException("无权操作该商品");
        }
        if (!"ON_SALE".equals(product.getProductStatus())) {
            throw new IllegalArgumentException("当前商品不在售，无需下架");
        }

        product.setProductStatus("OFF_SALE");
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
    }

    // 商家重新上架自己的商品
    @Transactional(rollbackFor = Exception.class)
    public void putOnSale(Long productId, Long sellerId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }
        if (!product.getSellerId().equals(sellerId)) {
            throw new IllegalArgumentException("无权操作该商品");
        }
        if (!"OFF_SALE".equals(product.getProductStatus())) {
            throw new IllegalArgumentException("当前商品不在下架状态");
        }
        // 库存为0不能上架
        if (product.getStock() == null || product.getStock() <= 0) {
            throw new IllegalArgumentException("商品库存不足，无法重新上架");
        }

        product.setProductStatus("ON_SALE");
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
    }
}