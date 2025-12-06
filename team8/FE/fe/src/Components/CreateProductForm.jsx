import React, { useState, useEffect } from "react";
import "./CreateProductForm.css";
import { useNavigate } from "react-router-dom";

const CreateProductForm = ({ onClose }) => {
    const [formData, setFormData] = useState({
        name: "",
        description: "",
        price: "",
        quantity: "",
        categoryId: "",
        brandId: "",
    });
    const navigate = useNavigate();

    const [categories, setCategories] = useState([]);
    const [brands, setBrands] = useState([]);

    // Fetch categories & brands
    useEffect(() => {
        const fetchData = async () => {
            try {
                const [catRes, brandRes] = await Promise.all([
                    fetch("http://localhost:8080/api/categories", { credentials: "include" }),
                    fetch("http://localhost:8080/api/brands", { credentials: "include" }),
                ]);

                const catData = await catRes.json();
                const brandData = await brandRes.json();

                setCategories(catData.data || []);
                setBrands(brandData.data || []);
            } catch (error) {
                console.error("Lỗi khi tải danh mục hoặc thương hiệu:", error);
            }
        };

        fetchData();
    }, []);

    const handleChange = (e) => {
        const { name, value } = e.target;
        setFormData((prev) => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (e) => {
        e.preventDefault();

        try {
            const response = await fetch("http://localhost:8080/api/products", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                },
                credentials: "include",
                body: JSON.stringify(formData),
            });

            if (!response.ok) throw new Error("Tạo sản phẩm thất bại");

            const result = await response.json();
            console.log("Tạo thành công:", result);
            alert("✅ Tạo sản phẩm thành công!");
            navigate("/admin");
            setTimeout(() => {
                onClose();
            }, 100);
        } catch (error) {
            console.error("Lỗi khi tạo sản phẩm:", error);
            alert("🚫 Không thể tạo sản phẩm. Vui lòng thử lại.");
        }
    };

    return (
        <div className="popup-overlay">
            <div className="popup-form">
                <h2 className="mb-4 text-xl font-bold">Tạo sản phẩm mới</h2>
                <form onSubmit={handleSubmit} className="form-fields">
                    <input
                        name="name"
                        placeholder="Tên sản phẩm"
                        value={formData.name}
                        onChange={handleChange}
                        required
                    />
                    <input
                        name="description"
                        placeholder="Mô tả"
                        value={formData.description}
                        onChange={handleChange}
                        required
                    />
                    <input
                        name="price"
                        type="number"
                        placeholder="Giá"
                        value={formData.price}
                        onChange={handleChange}
                        required
                    />
                    <input
                        name="quantity"
                        type="number"
                        placeholder="Số lượng"
                        value={formData.quantity}
                        onChange={handleChange}
                        required
                    />

                    {/* Category Dropdown */}
                    <select
                        name="categoryId"
                        value={formData.categoryId}
                        onChange={handleChange}
                        required
                    >
                        <option value="">-- Chọn danh mục --</option>
                        {categories.map((cat) => (
                            <option key={cat.id} value={cat.id}>
                                {cat.name}
                            </option>
                        ))}
                    </select>

                    {/* Brand Dropdown */}
                    <select
                        name="brandId"
                        value={formData.brandId}
                        onChange={handleChange}
                        required
                    >
                        <option value="">-- Chọn thương hiệu --</option>
                        {brands.map((brand) => (
                            <option key={brand.id} value={brand.id}>
                                {brand.name}
                            </option>
                        ))}
                    </select>

                    <div className="form-actions">
                        <button type="submit">Tạo</button>
                        <button type="button" onClick={onClose}>Hủy</button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default CreateProductForm;
